package org.example;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.text.PDFTextStripper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.Base64;

public class PDFImageExtractor {

    /**
     * Extract all images from a PDF document and return them as base64 strings
     */
    public static List<String> extractImagesAsBase64(String pdfPath) throws IOException {
        List<String> base64Images = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            for (PDPage page : document.getPages()) {
                PDResources resources = page.getResources();
                extractImagesFromResources(resources, base64Images);
            }
        }

        return base64Images;
    }

    /**
     * Extract images from PDF resources recursively
     */
    private static void extractImagesFromResources(PDResources resources, List<String> base64Images) throws IOException {
        if (resources == null) return;

        for (COSName name : resources.getXObjectNames()) {
            PDXObject xObject = resources.getXObject(name);

            if (xObject instanceof PDImageXObject) {
                PDImageXObject image = (PDImageXObject) xObject;
                String base64 = convertImageToBase64(image);
                if (base64 != null) {
                    base64Images.add(base64);
                }
            } else if (xObject instanceof PDFormXObject) {
                // Recursively check form XObjects for nested images
                PDFormXObject form = (PDFormXObject) xObject;
                extractImagesFromResources(form.getResources(), base64Images);
            }
        }
    }

    /**
     * Convert PDImageXObject to base64 string
     */
    private static String convertImageToBase64(PDImageXObject image) throws IOException {
        try {
            BufferedImage bufferedImage = image.getImage();
            if (bufferedImage == null) return null;

            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            // Determine image format
            String format = getImageFormat(image);
            ImageIO.write(bufferedImage, format, baos);

            byte[] imageBytes = baos.toByteArray();
            return Base64.getEncoder().encodeToString(imageBytes);

        } catch (Exception e) {
            System.err.println("Error converting image to base64: " + e.getMessage());
            return null;
        }
    }

    /**
     * Determine the image format
     */
    private static String getImageFormat(PDImageXObject image) {
        String suffix = image.getSuffix();
        if (suffix != null) {
            switch (suffix.toLowerCase()) {
                case "jpg":
                case "jpeg":
                    return "jpeg";
                case "png":
                    return "png";
                case "gif":
                    return "gif";
                case "bmp":
                    return "bmp";
                default:
                    return "png"; // Default fallback
            }
        }
        return "png"; // Default fallback
    }

    /**
     * Extract images with metadata (including dimensions and format)
     */
    public static List<ImageData> extractImagesWithMetadata(String pdfPath) throws IOException {
        List<ImageData> imageDataList = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            int pageNumber = 0;
            for (PDPage page : document.getPages()) {
                pageNumber++;
                PDResources resources = page.getResources();
                extractImagesWithMetadataFromResources(resources, imageDataList, pageNumber);
            }
        }

        return imageDataList;
    }

    private static void extractImagesWithMetadataFromResources(PDResources resources,
                                                               List<ImageData> imageDataList,
                                                               int pageNumber) throws IOException {
        if (resources == null) return;

        for (COSName name : resources.getXObjectNames()) {
            PDXObject xObject = resources.getXObject(name);

            if (xObject instanceof PDImageXObject) {
                PDImageXObject image = (PDImageXObject) xObject;
                String base64 = convertImageToBase64(image);

                if (base64 != null) {
                    ImageData imageData = new ImageData(
                            base64,
                            image.getWidth(),
                            image.getHeight(),
                            getImageFormat(image),
                            pageNumber,
                            name.toString()
                    );
                    imageDataList.add(imageData);
                }
            } else if (xObject instanceof PDFormXObject) {
                PDFormXObject form = (PDFormXObject) xObject;
                extractImagesWithMetadataFromResources(form.getResources(), imageDataList, pageNumber);
            }
        }
    }

    /**
     * Alternative method: Render entire PDF pages as images and convert to base64
     */
    public static List<String> renderPagesAsBase64Images(String pdfPath, float dpi) throws IOException {
        List<String> base64Images = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            PDFRenderer renderer = new PDFRenderer(document);

            for (int page = 0; page < document.getNumberOfPages(); page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, dpi, ImageType.RGB);

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(image, "png", baos);

                byte[] imageBytes = baos.toByteArray();
                String base64 = Base64.getEncoder().encodeToString(imageBytes);
                base64Images.add(base64);
            }
        }

        return base64Images;
    }

    /**
     * Data class to hold image information
     */
    public static class ImageData {
        private final String base64;
        private final int width;
        private final int height;
        private final String format;
        private final int pageNumber;
        private final String name;

        public ImageData(String base64, int width, int height, String format, int pageNumber, String name) {
            this.base64 = base64;
            this.width = width;
            this.height = height;
            this.format = format;
            this.pageNumber = pageNumber;
            this.name = name;
        }

        // Getters
        public String getBase64() { return base64; }
        public int getWidth() { return width; }
        public int getHeight() { return height; }
        public String getFormat() { return format; }
        public int getPageNumber() { return pageNumber; }
        public String getName() { return name; }

        @Override
        public String toString() {
            return String.format("Image[name=%s, page=%d, %dx%d, format=%s, base64_length=%d]",
                    name, pageNumber, width, height, format, base64.length());
        }
    }

    /**
     * Extract images from a specific page and return them as base64 strings
     */
    public static List<String> extractImagesFromPageAsBase64(String pdfPath, int pageNumber) throws IOException {
        List<String> base64Images = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            if (pageNumber < 1 || pageNumber > document.getNumberOfPages()) {
                throw new IllegalArgumentException("Page number " + pageNumber + " is out of range. Document has " +
                        document.getNumberOfPages() + " pages.");
            }

            PDPage page = document.getPage(pageNumber - 1); // Convert to 0-based index
            PDResources resources = page.getResources();
            extractImagesFromResources(resources, base64Images);
        }

        Iterator<String> it = base64Images.iterator();
        while (it.hasNext()) {
            if (it.next().indexOf("iVBORw0KGgoAAAANSUhEUgAAAC4AAAAPCAYAAA") != -1) {
                it.remove();
            }
        }

        return base64Images;
    }

    public static String extractImage(String pdfPath, int pageNumber) throws IOException {
        List<String> base64Images = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            if (pageNumber < 1 || pageNumber > document.getNumberOfPages()) {
                throw new IllegalArgumentException("Page number " + pageNumber + " is out of range. Document has " +
                        document.getNumberOfPages() + " pages.");
            }

            PDPage page = document.getPage(pageNumber - 1); // Convert to 0-based index
            PDResources resources = page.getResources();
            extractImagesFromResources(resources, base64Images);
        }

        Iterator<String> it = base64Images.iterator();
        while (it.hasNext()) {
            String next = it.next();
            if (next.contains("iVBOR") && next.contains("Jggg==")) {
                it.remove();
            }
        }
        if (base64Images.size() != 0) {
            return base64Images.getFirst();
        } else {
            return "";
        }
    }

    /**
     * Extract images from a specific page with metadata
     */
    public static List<ImageData> extractImagesFromPageWithMetadata(String pdfPath, int pageNumber) throws IOException {
        List<ImageData> imageDataList = new ArrayList<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            if (pageNumber < 1 || pageNumber > document.getNumberOfPages()) {
                throw new IllegalArgumentException("Page number " + pageNumber + " is out of range. Document has " +
                        document.getNumberOfPages() + " pages.");
            }

            PDPage page = document.getPage(pageNumber - 1); // Convert to 0-based index
            PDResources resources = page.getResources();
            extractImagesWithMetadataFromResources(resources, imageDataList, pageNumber);
        }

        return imageDataList;
    }

    /**
     * Render a specific page as an image and return as base64 string
     */
    public static String renderPageAsBase64Image(String pdfPath, int pageNumber, float dpi) throws IOException {
        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            if (pageNumber < 1 || pageNumber > document.getNumberOfPages()) {
                throw new IllegalArgumentException("Page number " + pageNumber + " is out of range. Document has " +
                        document.getNumberOfPages() + " pages.");
            }

            PDFRenderer renderer = new PDFRenderer(document);
            BufferedImage image = renderer.renderImageWithDPI(pageNumber - 1, dpi, ImageType.RGB).getSubimage((int)(0*dpi)/72,(int)(131*dpi)/72,(int)(576*dpi)/72,(int)(660*dpi)/72);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);

            byte[] imageBytes = baos.toByteArray();
            return Base64.getEncoder().encodeToString(imageBytes);
        }
    }

    public static BufferedImage renderPageAsBufferedImage(PDDocument document, int pageNumber,
                                                          int topx, int topy, int bottomx, int bottomy, float dpi) throws IOException {

        try {
            if (pageNumber < 1 || pageNumber > document.getNumberOfPages()) {
                throw new IllegalArgumentException("Page number " + pageNumber + " is out of range. Document has " +
                        document.getNumberOfPages() + " pages.");
            }

            // Get page dimensions to convert coordinates
            PDPage page = document.getPage(pageNumber - 1);
            PDRectangle mediaBox = page.getMediaBox();
            double pageHeight = mediaBox.getHeight(); // PDF page height in points

            // Calculate PDF rectangle from input coordinates
            double pdfX = Math.min(topx, bottomx);
            double pdfY = Math.min(topy, bottomy);
            double pdfWidth = Math.abs(bottomx - topx);
            double pdfHeight = Math.abs(bottomy - topy);

            //System.out.println("PDF Page size: " + mediaBox.getWidth() + " x " + pageHeight + " points");
            //System.out.println("Input PDF coords: topx=" + topx + ", topy=" + topy +
                  //  ", bottomx=" + bottomx + ", bottomy=" + bottomy);
            //System.out.println("Calculated PDF rect: x=" + pdfX + ", y=" + pdfY +
                   // ", width=" + pdfWidth + ", height=" + pdfHeight);

            // Render the full page
            PDFRenderer renderer = new PDFRenderer(document);
            BufferedImage fullImage = renderer.renderImageWithDPI(pageNumber - 1, dpi, ImageType.RGB);

            //System.out.println("Rendered image size: " + fullImage.getWidth() + " x " + fullImage.getHeight() + " pixels");

            // Convert PDF coordinates to image coordinates
            // Step 1: Convert PDF Y coordinate (bottom-left origin) to top-left origin
            double pdfYFromTop = pageHeight - pdfY - pdfHeight;

            // Step 2: Scale from PDF points to image pixels
            double scale = dpi / 72.0; // 72 points per inch

            int imageX = (int) Math.round(pdfX * scale);
            int imageY = (int) Math.round(pdfYFromTop * scale);
            int imageWidth = (int) Math.round(pdfWidth * scale);
            int imageHeight = (int) Math.round(pdfHeight * scale);

            //System.out.println("Converted image coords: x=" + imageX + ", y=" + imageY +
                   // ", width=" + imageWidth + ", height=" + imageHeight);

            // Bounds checking to prevent exceptions
            imageX = Math.max(0, Math.min(imageX, fullImage.getWidth() - 1));
            imageY = Math.max(0, Math.min(imageY, fullImage.getHeight() - 1));
            imageWidth = Math.min(imageWidth, fullImage.getWidth() - imageX);
            imageHeight = Math.min(imageHeight, fullImage.getHeight() - imageY);

            // Ensure positive dimensions
            if (imageWidth <= 0 || imageHeight <= 0) {
                throw new IllegalArgumentException("Invalid crop dimensions after bounds checking");
            }

            //System.out.println("Final crop coords: x=" + imageX + ", y=" + imageY +
                    //", width=" + imageWidth + ", height=" + imageHeight);

            return fullImage.getSubimage(imageX, imageY, imageWidth, imageHeight);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    public static String convertBufferedImageToBase64(BufferedImage bufferedImage) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            ImageIO.write(bufferedImage, "png", baos);
            byte[] imageBytes = baos.toByteArray();
            return Base64.getEncoder().encodeToString(imageBytes);
        } catch (IOException e) {
            e.printStackTrace();
            return null; // Or throw a custom exception
        }
    }

    public static int textOnWhatPage(String pdfPath, String keyword) {
        try {
            PDDocument document = Loader.loadPDF(new File(pdfPath));
            PDFTextStripper pdfStripper = new PDFTextStripper();
            int numberOfPages = document.getNumberOfPages();
            for (int i = 1; i<=numberOfPages; i++) {
                pdfStripper.setStartPage(i);
                pdfStripper.setEndPage(i);
                String pageText = pdfStripper.getText(document);
                if (pageText.contains(keyword)) {
                    return i;
                }
            }
            return -1;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    public static int textOnWhatPage(PDDocument document, String keyword) {
        try {
            PDFTextStripper pdfStripper = new PDFTextStripper();
            int numberOfPages = document.getNumberOfPages();
            for (int i = 1; i<=numberOfPages; i++) {
                pdfStripper.setStartPage(i);
                pdfStripper.setEndPage(i);
                String pageText = pdfStripper.getText(document);
                if (pageText.contains(keyword)) {
                    return i;
                }
            }
            return -1;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static int textOnWhatPage(PDDocument document, String keyword, int startPage) {
        try {
            PDFTextStripper pdfStripper = new PDFTextStripper();
            int numberOfPages = document.getNumberOfPages();
            for (int i = startPage; i<=numberOfPages; i++) {
                pdfStripper.setStartPage(i);
                pdfStripper.setEndPage(i);
                String pageText = pdfStripper.getText(document);
                if (pageText.contains(keyword)) {
                    return i;
                }
            }
            return -1;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Extract images from a range of pages
     */
    public static Map<Integer, List<String>> extractImagesFromPageRange(String pdfPath, int startPage, int endPage) throws IOException {
        Map<Integer, List<String>> pageImages = new HashMap<>();

        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            int totalPages = document.getNumberOfPages();

            // Validate page range
            if (startPage < 1 || endPage > totalPages || startPage > endPage) {
                throw new IllegalArgumentException("Invalid page range: " + startPage + "-" + endPage +
                        ". Document has " + totalPages + " pages.");
            }

            for (int pageNum = startPage; pageNum <= endPage; pageNum++) {
                List<String> imagesOnPage = extractImagesFromPageAsBase64(pdfPath, pageNum);
                pageImages.put(pageNum, imagesOnPage);
            }
        }

        return pageImages;
    }

    /**
     * Get the total number of pages in the PDF
     */
    public static int getPageCount(String pdfPath) throws IOException {
        try (PDDocument document = Loader.loadPDF(new File(pdfPath))) {
            return document.getNumberOfPages();
        }
    }

    /**
     * Check if a specific page contains any images
     */
    public static boolean pageContainsImages(String pdfPath, int pageNumber) throws IOException {
        List<String> images = extractImagesFromPageAsBase64(pdfPath, pageNumber);
        return !images.isEmpty();
    }

    /**
     * Example usage
     */
    public static void main(String[] args) {
        String pdfPath = "One-Variable Data (Level 1).pdf";

        try {
            // Get total page count
            int totalPages = getPageCount(pdfPath);
            //System.out.println("PDF has " + totalPages + " pages");

            // Method 1: Extract images from a specific page
            int targetPage = 1;
            //System.out.println("\nExtracting images from page " + targetPage + "...");
            List<String> pageImages = extractImagesFromPageAsBase64(pdfPath, targetPage);
            //System.out.println("Found " + pageImages.size() + " images on page " + targetPage);

            // Method 2: Extract images from specific page with metadata
            //System.out.println("\nExtracting images with metadata from page " + targetPage + "...");
            List<ImageData> pageImageData = extractImagesFromPageWithMetadata(pdfPath, targetPage);
            for (ImageData imageData : pageImageData) {
                //System.out.println(imageData);
            }

            // Method 3: Render a specific page as an image
            //System.out.println("\nRendering page " + targetPage + " as image...");
            String renderedPageBase64 = renderPageAsBase64Image(pdfPath, targetPage, 150f);
            //System.out.println("Rendered page as base64 string (length: " + renderedPageBase64.length() + ")");

            // Method 4: Extract images from a range of pages
            //System.out.println("\nExtracting images from pages 1-3...");
            Map<Integer, List<String>> rangeImages = extractImagesFromPageRange(pdfPath, 1, Math.min(3, totalPages));
            for (Map.Entry<Integer, List<String>> entry : rangeImages.entrySet()) {
                //System.out.println("Page " + entry.getKey() + " has " + entry.getValue().size() + " images");
            }

            // Method 5: Check which pages contain images
            //System.out.println("\nChecking which pages contain images...");
            for (int i = 1; i <= Math.min(5, totalPages); i++) {
                boolean hasImages = pageContainsImages(pdfPath, i);
                //System.out.println("Page " + i + ": " + (hasImages ? "contains images" : "no images"));
            }

            // Example: Save first image from first page for testing
            if (!pageImages.isEmpty()) {
                saveBase64Image(pageImages.get(0), "page_1_image_1.png");
                //System.out.println("Saved first image from page 1 as page_1_image_1.png");
            }

            // Example: Save rendered page as image
            saveBase64Image(renderedPageBase64, "rendered_page_1.png");
            //System.out.println("Saved rendered page 1 as rendered_page_1.png");

        } catch (IOException e) {
            System.err.println("Error processing PDF: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Helper method to save base64 image to file for testing
     */
    private static void saveBase64Image(String base64, String filename) throws IOException {
        byte[] imageBytes = Base64.getDecoder().decode(base64);
        try (FileOutputStream fos = new FileOutputStream(filename)) {
            fos.write(imageBytes);
        }
    }
}

