package org.example;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.StringWriter;
import java.util.List;

public class PDFTextLocator extends PDFTextStripper {

    private String searchPhrase;
    private float foundX = -1;
    private float foundY = -1;
    private boolean found = false;
    private StringBuilder pageText = new StringBuilder();
    private java.util.List<TextPosition> allPositions = new java.util.ArrayList<>();

    public PDFTextLocator() throws IOException {
        super();
    }

    /**
     * Debug method to see all text on a page
     */
    public static String getAllTextOnPage(PDDocument document, int page) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        StringWriter writer = new StringWriter();
        stripper.writeText(document, writer);
        return writer.toString();
    }

    /**
     * Main search method - finds text and returns coordinates
     */
    public static PDFSearchResult findText(PDDocument document, String phrase, int page) throws IOException {
        //System.out.println("=== Searching for: '" + phrase + "' on page " + page + " ===");

        PDFTextLocator locator = new PDFTextLocator();
        locator.searchPhrase = phrase.toLowerCase().trim(); // Normalize search
        locator.setSortByPosition(true);
        locator.setStartPage(page);
        locator.setEndPage(page);

        try {
            // Validate inputs
            if (page < 1 || page > document.getNumberOfPages()) {
                System.err.println("Invalid page number: " + page + " (document has " + document.getNumberOfPages() + " pages)");
                return new PDFSearchResult();
            }

            // Process the page
            locator.writeText(document, new OutputStreamWriter(new ByteArrayOutputStream()));

            PDFSearchResult result = new PDFSearchResult();
            result.found = locator.found;
            result.x = locator.foundX;
            result.y = locator.foundY;

            //System.out.println("Search completed. Found: " + result.found);
            //System.out.println("Raw coordinates before conversion: x=" + result.x + ", y=" + result.y);

            if (result.found && result.x != -1 && result.y != -1) {
                try {
                    // Convert from PDF coordinate system
                    float pageHeight = document.getPage(page - 1).getMediaBox().getHeight();
                    //System.out.println("Page height: " + pageHeight);

                    if (pageHeight <= 0) {
                        System.err.println("Invalid page height: " + pageHeight);
                        result.y = -2; // Special error code for invalid page height
                        return result;
                    }

                    float convertedY = pageHeight - result.y;
                    //System.out.println("Coordinate conversion: " + result.y + " -> " + convertedY);

                    // Handle edge cases where text appears outside page bounds
                    if (result.y > pageHeight) {
                        //System.out.println("Warning: Text Y coordinate (" + result.y + ") exceeds page height (" + pageHeight + ")");
                        //System.out.println("This text may be in margins or outside visible page area");
                        // Option 1: Clamp to page boundary
                        convertedY = Math.max(0, convertedY);
                        // Option 2: Use raw coordinate (uncomment if preferred)
                        // convertedY = result.y;
                        //System.out.println("Clamped Y coordinate to: " + convertedY);
                    }

                    // Validate converted coordinates
                    if (convertedY < 0) {
                        //System.out.println("Converted Y is negative, using absolute value: " + Math.abs(convertedY));
                        convertedY = Math.abs(convertedY);
                    }

                    if (convertedY > pageHeight) {
                        System.err.println("Warning: Converted Y coordinate " + convertedY + " is outside page bounds [0, " + pageHeight + "]");
                    }

                    result.y = convertedY;
                    //System.out.println("Final coordinates: x=" + result.x + ", y=" + result.y);

                } catch (Exception e) {
                    System.err.println("Error during coordinate conversion: " + e.getMessage());
                    e.printStackTrace();
                    result.y = -2; // Special error code for conversion failure
                }
            } else if (result.found) {
                System.err.println("Text found but coordinates are invalid: x=" + result.x + ", y=" + result.y);
                if (result.y == -1) {
                    result.y = -2; // Change -1 to -2 to indicate coordinate issue
                }
            } else {
                //System.out.println("Text not found. Page content preview:");
                String pageContent = locator.pageText.toString();
                if (pageContent.length() > 0) {
                    //System.out.println("First 200 chars: " + pageContent.substring(0, Math.min(200, pageContent.length())));
                    //System.out.println("Total page text length: " + pageContent.length());
                    //System.out.println("Does page contain search phrase? " + pageContent.toLowerCase().contains(locator.searchPhrase));

                    // Show more context for debugging
                    String compactContent = pageContent.replaceAll("\\s+", " ");
                    String superCompact = pageContent.replaceAll("\\s", "");
                    //System.out.println("Contains in compact form? " + compactContent.toLowerCase().contains(locator.searchPhrase));
                    //System.out.println("Contains in super-compact form? " + superCompact.toLowerCase().contains(locator.searchPhrase.replaceAll("\\s", "")));
                } else {
                    //System.out.println("No text found on page!");
                }
            }

            return result;

        } catch (Exception e) {
            System.err.println("Error during search: " + e.getMessage());
            e.printStackTrace();
            PDFSearchResult errorResult = new PDFSearchResult();
            errorResult.y = -2; // Error indicator
            return errorResult;
        }
    }

    @Override
    protected void writeString(String string, List<TextPosition> textPositions) throws IOException {
        if (found || searchPhrase == null) {
            return;
        }

        // Store original text and positions with their exact mapping
        int startIndex = pageText.length();
        pageText.append(string);

        // Store positions with their corresponding indices in the original text
        for (int i = 0; i < textPositions.size() && i < string.length(); i++) {
            if (startIndex + i < allPositions.size()) {
                // Extend list if needed
                while (allPositions.size() <= startIndex + i) {
                    allPositions.add(null);
                }
            } else {
                // Add to end of list
                while (allPositions.size() <= startIndex + i) {
                    allPositions.add(null);
                }
            }
            if (startIndex + i < allPositions.size() && i < textPositions.size()) {
                allPositions.set(startIndex + i, textPositions.get(i));
            }
        }

        // Ensure allPositions list is large enough
        while (allPositions.size() < pageText.length()) {
            allPositions.add(null);
        }

        // Try multiple search strategies
        String originalText = pageText.toString();
        String normalizedText = originalText.toLowerCase().replaceAll("\\s+", " ");
        String compactText = originalText.toLowerCase().replaceAll("\\s", "");

        int matchIndex = -1;
        String matchType = "";

        // Strategy 1: Exact match in original text
        if (originalText.toLowerCase().contains(searchPhrase)) {
            matchIndex = originalText.toLowerCase().indexOf(searchPhrase);
            matchType = "exact";
        }
        // Strategy 2: Match in normalized text (spaces collapsed)
        else if (normalizedText.contains(searchPhrase)) {
            int normalizedIndex = normalizedText.indexOf(searchPhrase);
            matchIndex = mapNormalizedToOriginal(originalText, normalizedIndex);
            matchType = "normalized";
        }
        // Strategy 3: Match in compact text (no spaces) - for multi-line numbers
        else {
            String compactPhrase = searchPhrase.replaceAll("\\s", "");
            if (compactText.contains(compactPhrase)) {
                int compactIndex = compactText.indexOf(compactPhrase);
                matchIndex = mapCompactToOriginal(originalText, compactIndex);
                matchType = "compact";
            }
        }

        if (matchIndex >= 0) {
            //System.out.println("MATCH FOUND using " + matchType + " strategy!");
            //System.out.println("Phrase: '" + searchPhrase + "'");
            //System.out.println("Found at original text index: " + matchIndex);
            //System.out.println("Total positions available: " + allPositions.size());

            // Find the best position for this index
            TextPosition bestPosition = findPositionAtIndex(matchIndex);

            if (bestPosition != null) {
                foundX = bestPosition.getXDirAdj();
                foundY = bestPosition.getYDirAdj();
                found = true;

                //System.out.println("Using position from character: '" + bestPosition.getUnicode() + "'");
                //System.out.println("Raw coordinates: x=" + foundX + ", y=" + foundY);
                //System.out.println("Position details: " + bestPosition.toString());

                // Validate coordinates
                if (foundX < 0 || foundY < 0) {
                    System.err.println("Warning: Negative coordinates found! x=" + foundX + ", y=" + foundY);
                }

                // Show context
                int start = Math.max(0, matchIndex - 20);
                int end = Math.min(originalText.length(), matchIndex + Math.max(searchPhrase.length(), 20));
                //System.out.println("Context in original: '" + originalText.substring(start, end).replace("\n", "\\n") + "'");
            } else {
                //System.out.println("Could not find valid position for index " + matchIndex);
                //System.out.println("Available positions: " + countNonNullPositions() + " out of " + allPositions.size());
            }
        }
    }

    private TextPosition findPositionAtIndex(int index) {
        // Try to get the exact position
        if (index >= 0 && index < allPositions.size() && allPositions.get(index) != null) {
            return allPositions.get(index);
        }

        // Look for nearby non-null positions
        int searchRadius = 10;
        for (int offset = 1; offset <= searchRadius; offset++) {
            // Try after the index
            int afterIndex = index + offset;
            if (afterIndex < allPositions.size() && allPositions.get(afterIndex) != null) {
                //System.out.println("Using position " + offset + " characters after target");
                return allPositions.get(afterIndex);
            }

            // Try before the index
            int beforeIndex = index - offset;
            if (beforeIndex >= 0 && beforeIndex < allPositions.size() && allPositions.get(beforeIndex) != null) {
                //System.out.println("Using position " + offset + " characters before target");
                return allPositions.get(beforeIndex);
            }
        }

        // Find any non-null position as last resort
        for (int i = 0; i < allPositions.size(); i++) {
            if (allPositions.get(i) != null) {
                //System.out.println("Using fallback position at index " + i + " (target was " + index + ")");
                return allPositions.get(i);
            }
        }

        return null;
    }

    private int mapNormalizedToOriginal(String original, int normalizedIndex) {
        // Map position in normalized text back to original text
        String normalized = original.toLowerCase().replaceAll("\\s+", " ");
        if (normalizedIndex >= normalized.length()) return -1;

        int originalIndex = 0;
        int normalizedCount = 0;

        while (originalIndex < original.length() && normalizedCount < normalizedIndex) {
            char origChar = Character.toLowerCase(original.charAt(originalIndex));
            if (Character.isWhitespace(origChar)) {
                // Skip consecutive whitespace in original
                while (originalIndex < original.length() && Character.isWhitespace(original.charAt(originalIndex))) {
                    originalIndex++;
                }
                normalizedCount++; // This represents one space in normalized
            } else {
                originalIndex++;
                normalizedCount++;
            }
        }

        return Math.min(originalIndex, original.length() - 1);
    }

    private int mapCompactToOriginal(String original, int compactIndex) {
        // Map position in compact text (no spaces) back to original text
        int originalIndex = 0;
        int compactCount = 0;

        while (originalIndex < original.length() && compactCount < compactIndex) {
            if (!Character.isWhitespace(original.charAt(originalIndex))) {
                compactCount++;
            }
            if (compactCount < compactIndex) {
                originalIndex++;
            }
        }

        return originalIndex;
    }

    private int countNonNullPositions() {
        int count = 0;
        for (TextPosition pos : allPositions) {
            if (pos != null) count++;
        }
        return count;
    }

    @Override
    protected void writeLineSeparator() throws IOException {
        if (!found && searchPhrase != null) {
            pageText.append(" "); // Use space to keep words separate
        }
        super.writeLineSeparator();
    }

    @Override
    protected void startPage(org.apache.pdfbox.pdmodel.PDPage page) throws IOException {
        // Reset for new page
        pageText = new StringBuilder();
        allPositions = new java.util.ArrayList<>();
        found = false;
        foundX = -1;
        foundY = -1;
        super.startPage(page);
    }

    /**
     * Enhanced search method with coordinate handling options
     */
    public static PDFSearchResult findTextWithOptions(PDDocument document, String phrase, int page, CoordinateHandling handling) throws IOException {
        //System.out.println("=== Searching with options for: '" + phrase + "' on page " + page + " ===");

        PDFSearchResult result = findText(document, phrase, page);

        if (result.found && handling != CoordinateHandling.DEFAULT) {
            try {
                float pageHeight = document.getPage(page - 1).getMediaBox().getHeight();
                float rawY = pageHeight - result.y; // Convert back to raw

                switch (handling) {
                    case RAW_COORDINATES:
                        //System.out.println("Using raw PDF coordinates (no conversion)");
                        result.y = rawY;
                        break;

                    case CLAMP_TO_PAGE:
                        //System.out.println("Clamping coordinates to page boundaries");
                        result.y = Math.max(0, Math.min(pageHeight, result.y));
                        break;

                    case RELATIVE_FROM_BOTTOM:
                        //System.out.println("Using distance from bottom of page");
                        result.y = Math.max(0, rawY);
                        break;
                }

                //System.out.println("Final coordinates with " + handling + ": x=" + result.x + ", y=" + result.y);

            } catch (Exception e) {
                System.err.println("Error in coordinate handling: " + e.getMessage());
            }
        }

        return result;
    }

    /**
     * Coordinate handling options
     */
    public enum CoordinateHandling {
        DEFAULT,           // Standard conversion (page height - raw Y)
        RAW_COORDINATES,   // Use raw PDF coordinates without conversion
        CLAMP_TO_PAGE,     // Clamp coordinates to page boundaries
        RELATIVE_FROM_BOTTOM // Distance from bottom of page
    }

    /**
     * Legacy method for backward compatibility
     */
    public static double GetCoordinates(PDDocument document, String phrase, int page) throws IOException {
        PDFSearchResult result = findText(document, phrase, page);
        return result.found ? result.y : -1;
    }
    public static class PDFSearchResult {
        public boolean found = false;
        public float x = -1;
        public float y = -1;

        @Override
        public String toString() {
            return found ? String.format("Found at (%.2f, %.2f)", x, y) : "Not found";
        }
    }

    /**
     * Debug method to help troubleshoot
     */
    public static void debugSearch(PDDocument document, String phrase, int page) throws IOException {
        System.out.println("=== DEBUG SEARCH ===");
        System.out.println("Looking for: '" + phrase + "'");
        System.out.println("Page: " + page);

        // First, show what text is actually on the page
        String pageText = getAllTextOnPage(document, page);
        System.out.println("Full page text length: " + pageText.length());
        System.out.println("First 500 characters:");
        System.out.println(pageText.substring(0, Math.min(500, pageText.length())));

        // Check if the phrase exists (case insensitive)
        boolean containsExact = pageText.contains(phrase);
        boolean containsLower = pageText.toLowerCase().contains(phrase.toLowerCase());

        System.out.println("Contains exact phrase: " + containsExact);
        System.out.println("Contains phrase (case insensitive): " + containsLower);

        if (containsLower) {
            int index = pageText.toLowerCase().indexOf(phrase.toLowerCase());
            System.out.println("Phrase found at index: " + index);
            int start = Math.max(0, index - 50);
            int end = Math.min(pageText.length(), index + phrase.length() + 50);
            System.out.println("Context: '" + pageText.substring(start, end) + "'");
        }

        // Now try the actual search
        PDFSearchResult result = findText(document, phrase, page);
        System.out.println("Search result: " + result);
    }
}