
package com.jobfinder.algorithms.spell;

// Origin: Nilang Jotaniya, Assignment 2/3 Task 1 (spell checking). Copied into the final
// project unchanged apart from the package name.

import java.util.ArrayList;
import java.util.List;

/**
 * Stores the vocabulary words using cuckoo hashing.
 */
public class CuckooHashTable {

    private String[] table1;
    private String[] table2;
    private int capacity;
    private int size;

    public CuckooHashTable(int capacity) {
        this.capacity = Math.max(11, capacity);

        table1 = new String[this.capacity];
        table2 = new String[this.capacity];

        size = 0;
    }

    // Returns the first hash position.
    private int hash1(String word) {
        return Math.floorMod(word.hashCode(), capacity);
    }

    // Returns the second hash position.
    private int hash2(String word) {
        int hash = word.hashCode();

        hash ^= (hash >>> 16);
        hash *= 0x45d9f3b;
        hash ^= (hash >>> 16);

        return Math.floorMod(hash, capacity);
    }

    // Checks whether the word is already stored or not.
    public boolean contains(String word) {

        if (word == null || word.isBlank()) {
            return false;
        }

        word = word.toLowerCase().trim();

        int position1 = hash1(word);
        int position2 = hash2(word);

        return word.equals(table1[position1])
                || word.equals(table2[position2]);
    }

    // Adds the word if it doesn't already exist.
    public void add(String word) {

        if (word == null || word.isBlank()) {
            return;
        }

        word = word.toLowerCase().trim();

        if (contains(word)) {
            return;
        }

        if (insertWithoutResize(word)) {
            size++;
        } else {
            resizeAndRehash(word);
        }
    }

    // This inserts a word using alternating hash positions.
    private boolean insertWithoutResize(String word) {

        String[] original1 = table1.clone();
        String[] original2 = table2.clone();

        String current = word;

        for (int i = 0; i < capacity * 2; i++) {

            int position1 = hash1(current);

            if (table1[position1] == null) {
                table1[position1] = current;
                return true;
            }

            String displaced = table1[position1];
            table1[position1] = current;
            current = displaced;

            int position2 = hash2(current);

            if (table2[position2] == null) {
                table2[position2] = current;
                return true;
            }

            displaced = table2[position2];
            table2[position2] = current;
            current = displaced;
        }

        // Restores the table 1 and table 2 if the insertion fails.
        table1 = original1;
        table2 = original2;

        return false;
    }

    // Expands the table 1 and table 2 and then reinserts all stored words.
    private void resizeAndRehash(String newWord) {

        List<String> words = new ArrayList<>();

        for (String word : table1) {
            if (word != null) {
                words.add(word);
            }
        }

        for (String word : table2) {
            if (word != null) {
                words.add(word);
            }
        }

        words.add(newWord);

        // Preserves the original vocabulary if resizing fails.
        int oldCapacity = capacity;
        String[] oldTable1 = table1.clone();
        String[] oldTable2 = table2.clone();

        for (int attempt = 0; attempt < 15; attempt++) {

            capacity = capacity * 2;

            table1 = new String[capacity];
            table2 = new String[capacity];

            boolean successful = true;

            for (String word : words) {

                if (!insertWithoutResize(word)) {
                    successful = false;
                    break;
                }
            }

            if (successful) {
                size = words.size();
                return;
            }
        }

        // Restore the previous tables after all attempts fail.
        capacity = oldCapacity;
        table1 = oldTable1;
        table2 = oldTable2;

        throw new IllegalStateException(
                "Unable to rehash vocabulary after multiple attempts."
        );
    }

    // Returns the number of stored words.
    public int size() {
        return size;
    }

    // Returns all words stored in the hash tables.
    public List<String> getAllWords() {

        List<String> words = new ArrayList<>();

        for (String word : table1) {
            if (word != null) {
                words.add(word);
            }
        }

        for (String word : table2) {
            if (word != null) {
                words.add(word);
            }
        }

        return words;
    }
}
