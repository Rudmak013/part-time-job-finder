package com.jobfinder.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.jobfinder.dto.JobSummary;
import com.jobfinder.dto.SearchDtos.SearchHit;

/** Writes search results as CSV, in the same column order as the group's combined dataset plus the rank score. */
@Service
public class ExportService {

    public String toCsv(List<SearchHit> hits) {
        StringBuilder sb = new StringBuilder("Rank,Score,Company,Job Title,Category,Job Type,Location,Posted,Hourly Wage,Job URL\r\n");
        int rank = 1;
        for (SearchHit h : hits) {
            JobSummary j = h.job();
            sb.append(rank++).append(',').append(h.score()).append(',')
              .append(cell(j.company())).append(',').append(cell(j.title())).append(',')
              .append(cell(j.category())).append(',').append(cell(j.jobType())).append(',')
              .append(cell(j.location())).append(',').append(cell(j.postedDate())).append(',')
              .append(j.hourlyWage() == null ? "" : j.hourlyWage()).append(',')
              .append(cell(j.sourceUrl())).append("\r\n");
        }
        return sb.toString();
    }

    /** Quotes every text cell and doubles inner quotes. A leading = + - @ is prefixed with ' so spreadsheets do not run it as a formula. */
    static String cell(String v) {
        String s = v == null ? "" : v.replaceAll("[\\r\\n]+", " ");
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
