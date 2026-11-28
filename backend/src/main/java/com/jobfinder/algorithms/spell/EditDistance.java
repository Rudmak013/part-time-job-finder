
package com.jobfinder.algorithms.spell;

// Origin: Nilang Jotaniya, Assignment 2/3 Task 1 (spell checking). Copied into the final
// project unchanged apart from the package name.

public class EditDistance {

    /**
     * Calculates the minimum number of insertions, deletions,
     * and replacements required to transform one word into another.
     *
     * Time Complexity: O(m * n)
     * Space Complexity: O(min(m, n))
     */
    public static int calculate(String first, String second) {

        // Validate the input words.
        if (first == null || second == null) {
            throw new IllegalArgumentException(
                    "Words cannot be null."
            );
        }

        // Normalize both words for case-insensitive comparison.
        first = first.toLowerCase();
        second = second.toLowerCase();

        // Handle identical words immediately.
        if (first.equals(second)) {
            return 0;
        }

        // An empty word requires one operation per character.
        if (first.isEmpty()) {
            return second.length();
        }

        if (second.isEmpty()) {
            return first.length();
        }

        // Keep the shorter word as the column dimension.
        if (first.length() < second.length()) {
            String temporary = first;
            first = second;
            second = temporary;
        }

        int firstLength = first.length();
        int secondLength = second.length();

        // Store the previous and current DP rows.
        int[] previousRow = new int[secondLength + 1];
        int[] currentRow = new int[secondLength + 1];

        // Initialize the distance from an empty word.
        for (int column = 0; column <= secondLength; column++) {
            previousRow[column] = column;
        }

        // Process each character of the first word.
        for (int row = 1; row <= firstLength; row++) {

            // Removing all characters gives an empty word.
            currentRow[0] = row;

            char firstCharacter = first.charAt(row - 1);

            for (int column = 1;
                    column <= secondLength;
                    column++) {

                char secondCharacter =
                        second.charAt(column - 1);

                // Matching characters do not add an operation.
                int replacementCost =
                        firstCharacter == secondCharacter ? 0 : 1;

                // Insert a character into the first word.
                int insertion =
                        currentRow[column - 1] + 1;

                // Remove a character from the first word.
                int deletion =
                        previousRow[column] + 1;

                // Replace a character when necessary.
                int replacement =
                        previousRow[column - 1] + replacementCost;

                // Select the cheapest operation.
                currentRow[column] = Math.min(
                        insertion,
                        Math.min(deletion, replacement)
                );
            }

            // Move the current results into the previous row.
            int[] temporaryRow = previousRow;
            previousRow = currentRow;
            currentRow = temporaryRow;
        }

        // The final cell contains the minimum edit distance.
        return previousRow[secondLength];
    }
}
