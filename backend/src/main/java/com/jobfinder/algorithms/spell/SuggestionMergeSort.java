package com.jobfinder.algorithms.spell;

// Origin: Nilang Jotaniya, Assignment 2/3 Task 1 (spell checking). Copied into the final
// project unchanged apart from the package name.

// Organizes the spelling suggestions using Merge Sort. Suggestions are then ordered by the edit distance. 
// When two suggestions have the same distance, their words are arranged alphabetically.

public class SuggestionMergeSort {

    public static class Suggestion {

        private String word;

        private int distance;

        public Suggestion(String word, int distance) {
            this.word = word;
            this.distance = distance;
        }

        public String getWord() {
            return word;
        }
        
        public int getDistance() {
            return distance;
        }
    }

    public static void sort(Suggestion[] suggestions) {

        if (suggestions == null || suggestions.length < 2) {
            return;
        }

        Suggestion[] temporary =
                new Suggestion[suggestions.length];

        mergeSort(
                suggestions,
                temporary,
                0,
                suggestions.length - 1
        );
    }

    // Divides the array into smaller sections and sorts each section recursively.
    static void mergeSort(
            Suggestion[] suggestions,
            Suggestion[] temporary,
            int left,
            int right) {

        if (left >= right) {
            return;
        }

        int middle = left + (right - left) / 2;

        mergeSort(
                suggestions,
                temporary,
                left,
                middle
        );

        mergeSort(
                suggestions,
                temporary,
                middle + 1,
                right
        );

        merge(
                suggestions,
                temporary,
                left,
                middle,
                right
        );
    }

    // Combines two sorted sections into one.
    private static void merge(
            Suggestion[] suggestions,
            Suggestion[] temporary,
            int left,
            int middle,
            int right) {

        int firstIndex = left;

        int secondIndex = middle + 1;

        int destination = left;

        // Selects the smaller suggestion from the two sorted sections.
        while (firstIndex <= middle
                && secondIndex <= right) {

            // Uses the  edit distance method first and then alphabetical order as the tie-breaker.
            if (compare(
                    suggestions[firstIndex],
                    suggestions[secondIndex]) <= 0) {

                // Copies the next element from the first section.
                temporary[destination++] =
                        suggestions[firstIndex++];

            } else {
                temporary[destination++] =
                        suggestions[secondIndex++];
            }
        }

        while (firstIndex <= middle) {

            temporary[destination++] =
                    suggestions[firstIndex++];
        }

        while (secondIndex <= right) {

            temporary[destination++] =
                    suggestions[secondIndex++];
        }

        for (int position = left;
                position <= right;
                position++) {

            suggestions[position] =
                    temporary[position];
        }
    }

    
     //  Determines which suggestion should appear first. 
     //  Smaller edit distances have higher priority. Alphabetical order is used when distances match.

    private static int compare(
            Suggestion first,
            Suggestion second) {

        int distanceComparison = Integer.compare(
                first.getDistance(),
                second.getDistance()
        );
        if (distanceComparison == 0) {

            return first.getWord().compareTo(
                    second.getWord()
            );
        }

        return distanceComparison;
    }
}