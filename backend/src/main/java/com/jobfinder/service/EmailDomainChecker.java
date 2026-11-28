package com.jobfinder.service;

import java.util.Hashtable;
import java.util.Locale;
import java.util.Map;

import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Second step of the email check, after the regex: can the domain receive mail at all?
 *  - common misspellings of big providers are caught first ("gmial.com" -> did you mean gmail.com?)
 *  - then a DNS lookup: the domain needs an MX record (or, per RFC 5321, an A record as a fallback)
 * If DNS itself is unreachable the address is accepted, so an offline server never blocks sign-up.
 * This proves the domain exists, not that the mailbox exists; only a confirmation email can prove that.
 */
@Component
public class EmailDomainChecker {

    public enum Result { OK, NO_MAIL_SERVER, TYPO }

    public record Check(Result result, String suggestion) {
    }

    private static final Logger log = LoggerFactory.getLogger(EmailDomainChecker.class);

    private static final Map<String, String> TYPOS = Map.ofEntries(
            Map.entry("gmial.com", "gmail.com"), Map.entry("gmal.com", "gmail.com"), Map.entry("gmai.com", "gmail.com"),
            Map.entry("gmail.co", "gmail.com"), Map.entry("gmail.con", "gmail.com"), Map.entry("gnail.com", "gmail.com"),
            Map.entry("gamil.com", "gmail.com"), Map.entry("hotmial.com", "hotmail.com"), Map.entry("hotmail.co", "hotmail.com"),
            Map.entry("hotmai.com", "hotmail.com"), Map.entry("outlok.com", "outlook.com"), Map.entry("outlook.co", "outlook.com"),
            Map.entry("yahooo.com", "yahoo.com"), Map.entry("yaho.com", "yahoo.com"), Map.entry("yahoo.co", "yahoo.com"),
            Map.entry("iclod.com", "icloud.com"), Map.entry("icloud.co", "icloud.com"), Map.entry("uwindsor.com", "uwindsor.ca"));

    private final boolean dnsEnabled;

    public EmailDomainChecker(@Value("${app.email.check-domain:true}") boolean dnsEnabled) {
        this.dnsEnabled = dnsEnabled;
    }

    public Check check(String email) {
        String domain = email.substring(email.lastIndexOf('@') + 1).toLowerCase(Locale.ROOT);
        String fix = TYPOS.get(domain);
        if (fix != null) {
            return new Check(Result.TYPO, email.substring(0, email.lastIndexOf('@') + 1) + fix);
        }
        if (!dnsEnabled) {
            return new Check(Result.OK, null);
        }
        Boolean found = hasMailRecords(domain);
        if (Boolean.TRUE.equals(found)) {
            return new Check(Result.OK, null);
        }
        // Not found (or DNS error): make sure DNS works at all by looking up a domain that certainly exists.
        // Some networks answer "not found" for everything; never block sign-up because of that.
        if (found == null || !Boolean.TRUE.equals(hasMailRecords(CANARY))) {
            log.warn("Email domain check skipped: DNS is not answering on this server");
            return new Check(Result.OK, null);
        }
        return new Check(Result.NO_MAIL_SERVER, null);
    }

    private static final String CANARY = "gmail.com";

    /** TRUE = MX/A/AAAA record found, FALSE = domain has none or does not exist, null = DNS error. */
    private static Boolean hasMailRecords(String domain) {
        Hashtable<String, String> env = new Hashtable<>();
        env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
        env.put("com.sun.jndi.dns.timeout.initial", "2000");
        env.put("com.sun.jndi.dns.timeout.retries", "1");
        try {
            Attributes attrs = new InitialDirContext(env).getAttributes(domain, new String[] {"MX", "A", "AAAA"});
            for (String type : new String[] {"MX", "A", "AAAA"}) {
                Attribute a = attrs.get(type);
                if (a != null && a.size() > 0) {
                    return Boolean.TRUE;
                }
            }
            return Boolean.FALSE;
        } catch (javax.naming.NameNotFoundException noSuchDomain) {
            return Boolean.FALSE;
        } catch (NamingException dnsDown) {
            return null;
        }
    }
}
