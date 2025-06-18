package org.example;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.IntStream;

public class Main {
    public static void main(String[] args) {

        String filePath = args[0];

        String fileName = args[1];

        String delim = "|";


        PrintWriter writer = null;
        PrintWriter logger = null;

        File f = new File(fileName);
        File log = new File(f.getParent() + "/log.txt");
        try {
            f.createNewFile();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        try {
            log.createNewFile();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        try {
            OutputStream os = new FileOutputStream(f);
            writer = new PrintWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8));
        } catch (Exception e) {

        }
        try {
            OutputStream os = new FileOutputStream(log);
            logger = new PrintWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8));
        } catch (Exception e) {

        }


        writer.println("Assessment" + delim + "Test" + delim + "Domain" + delim + "Skill" + delim + "Difficulty" + delim + "QuestionText" + delim + "QuestionID" + delim + "QuestionAnswerChoiceA" + delim + "QuestionAnswerChoiceB" + delim + "QuestionAnswerChoiceC" + delim + "QuestionAnswerChoiceD" + delim + "QImage" + delim + "AImage" + delim + "Answer" + delim + "Rationale");
        logger.println("Log File for " + fileName + " as of date: " + java.time.LocalDate.now() + ", started at time: " + java.time.LocalTime.now());

        StringBuilder outputBuffer = new StringBuilder();
        StringBuilder logBuffer = new StringBuilder();

        try (PDDocument document = Loader.loadPDF(new File(filePath))) {
            // Extract text from the entire document
            PDFTextStripper pdfStripper = new PDFTextStripper();
            String text = pdfStripper.getText(document);
            text = text.replace("ID: ", "");
            String[] questions = text.split("Question ID ");
            //System.out.println(Arrays.toString(questions));
            // Buffer output and log messages
            ConcurrentLinkedQueue<String> outputQueue = new ConcurrentLinkedQueue<>();
            ConcurrentLinkedQueue<String> logQueue = new ConcurrentLinkedQueue<>();
            IntStream.range(1, questions.length).parallel().forEach(i -> {
                try {
                    String currQ = questions[i];
                    String Test, Domain, Skill, Difficulty, QuestionText, QuestionID, QuestionAnswerChoiceA, QuestionAnswerChoiceB, QuestionAnswerChoiceC, QuestionAnswerChoiceD, Image, QImage, Answer, Rationale, Assessment, AImage;
                    String localQuestions = questions[i].substring(questions[i].indexOf("\n"));

                    QuestionID = localQuestions.substring(0, localQuestions.indexOf("\n", 1)).replace("\n", " ").strip();
                    localQuestions = localQuestions.substring(localQuestions.indexOf("\n", 1));

                    QuestionText = localQuestions.substring(0, localQuestions.indexOf("\nA. ", 1)).replace("\n", " ").strip();
                    Assessment = localQuestions.substring(localQuestions.indexOf("Assessment\n") + 10, localQuestions.indexOf("\nTest", 1)).replace("\n", " ").strip();
                    Test = localQuestions.substring(localQuestions.indexOf("Test\n") + 5, localQuestions.indexOf("\nDomain", 1)).replace("\n", " ").strip();
                    Domain = localQuestions.substring(localQuestions.indexOf("Domain\n") + 7, localQuestions.indexOf("\nSkill", 1)).replace("\n", " ").strip();
                    Skill = localQuestions.substring(localQuestions.indexOf("Skill\n") + 6, localQuestions.indexOf("\nDifficulty", 1)).replace("\n", " ").strip();
                    Difficulty = localQuestions.substring(localQuestions.indexOf("Question Difficulty:") + 20, localQuestions.indexOf("\n", localQuestions.indexOf("Question Difficulty:") + 20)).replace("\n", " ").strip();
                    localQuestions = localQuestions.substring(0, localQuestions.indexOf("Assessment\n")) + localQuestions.substring(localQuestions.indexOf("Difficulty\n") + 10);
                    Answer = localQuestions.substring(localQuestions.indexOf("Correct Answer:") + 16, localQuestions.indexOf("\n", localQuestions.indexOf("Correct Answer:") + 16)).replace("\n", " ").strip();
                    Rationale = localQuestions.substring(localQuestions.indexOf("Rationale\n") + 9, localQuestions.indexOf("Question Difficulty") - 1);
                    localQuestions = localQuestions.substring(0, localQuestions.indexOf(QuestionID, 5));

                    if (localQuestions.contains("A. ")) {
                        int indexA = localQuestions.indexOf("A. ");
                        int indexB = localQuestions.indexOf("\nB. ", indexA + 3);
                        int indexC = localQuestions.indexOf("\nC. ", indexB + 3);
                        int indexD = localQuestions.indexOf("\nD. ", indexC + 3);
                        if (indexA != -1 && indexB != -1 && indexC != -1 && indexD != -1) {
                            QuestionAnswerChoiceA = localQuestions.substring(indexA + 3, indexB).replace("\n", " ").strip();
                            QuestionAnswerChoiceB = localQuestions.substring(indexB + 3, indexC).replace("\n", " ").strip();
                            QuestionAnswerChoiceC = localQuestions.substring(indexC + 3, indexD).replace("\n", " ").strip();
                            int nextBreak = localQuestions.indexOf("\u00A0", indexD + 3);
                            if (nextBreak != -1) {
                                QuestionAnswerChoiceD = localQuestions.substring(indexD + 3, nextBreak).replace("\n", " ").strip();
                            } else {
                                int nextNewline = localQuestions.indexOf("\n", indexD + 3);
                                QuestionAnswerChoiceD = localQuestions.substring(indexD + 3, nextNewline).replace("\n", " ").strip();
                            }
                        } else {
                            QuestionAnswerChoiceA = "FILL IN BLANK";
                            QuestionAnswerChoiceB = "FILL IN BLANK";
                            QuestionAnswerChoiceC = "FILL IN BLANK";
                            QuestionAnswerChoiceD = "FILL IN BLANK";
                        }
                    } else {
                        QuestionAnswerChoiceA = "FILL IN BLANK";
                        QuestionAnswerChoiceB = "FILL IN BLANK";
                        QuestionAnswerChoiceC = "FILL IN BLANK";
                        QuestionAnswerChoiceD = "FILL IN BLANK";
                    }

                    // Image extraction logic (thread-safe, but document is not thread-safe)
                    BufferedImage questionImage = null;
                    BufferedImage answerImage = null;
                    try (PDDocument threadDoc = Loader.loadPDF(new File(filePath))) {
                        int pageTopQ = PDFImageExtractor.textOnWhatPage(threadDoc, "ID: " + QuestionID, 1);
                        int pageBottomQ = PDFImageExtractor.textOnWhatPage(threadDoc, QuestionID + " Ans", pageTopQ);
                        int topYQ = (int) PDFTextLocator.GetCoordinates(threadDoc, "ID: " + QuestionID, pageTopQ);
                        int bottomYQ = (int) PDFTextLocator.GetCoordinates(threadDoc, QuestionID + " Ans", pageBottomQ);
                        boolean differentPage = pageTopQ != pageBottomQ;
                        if (differentPage) {
                            BufferedImage topQ = PDFImageExtractor.renderPageAsBufferedImage(threadDoc, pageTopQ, 0, topYQ - 10, 612, 0, 72);
                            BufferedImage bottomQ = PDFImageExtractor.renderPageAsBufferedImage(threadDoc, pageBottomQ, 0, 792, 612, bottomYQ + 20, 72);
                            questionImage = new BufferedImage(topQ.getWidth(), topQ.getHeight() + bottomQ.getHeight(), BufferedImage.TYPE_INT_RGB);
                            Graphics2D g = questionImage.createGraphics();
                            g.drawImage(topQ, 0, 0, null);
                            g.drawImage(bottomQ, 0, topQ.getHeight(), null);
                            g.dispose();
                        } else {
                            questionImage = PDFImageExtractor.renderPageAsBufferedImage(threadDoc, pageTopQ, 0, topYQ - 10, 612, bottomYQ + 20, 72);
                        }
                        int topYAPage = PDFImageExtractor.textOnWhatPage(threadDoc, "Rationale", pageBottomQ);
                        int topYA = (int) PDFTextLocator.GetCoordinates(threadDoc, "Rationale", topYAPage);
                        int bottomYAPage = PDFImageExtractor.textOnWhatPage(threadDoc, "Question Difficulty", topYAPage);
                        int bottomYA = (int) PDFTextLocator.GetCoordinates(threadDoc, "Question Difficulty", bottomYAPage);
                        boolean differentPageA = topYAPage != bottomYAPage;
                        if (differentPageA) {
                            BufferedImage topA = PDFImageExtractor.renderPageAsBufferedImage(threadDoc, pageBottomQ, 0, topYA - 10, 612, 0, 72);
                            BufferedImage bottomA = PDFImageExtractor.renderPageAsBufferedImage(threadDoc, bottomYAPage, 0, 792, 612, bottomYA+10, 72);
                            answerImage = new BufferedImage(topA.getWidth(), topA.getHeight() + bottomA.getHeight(), BufferedImage.TYPE_INT_RGB);
                            Graphics2D g = answerImage.createGraphics();
                            g.drawImage(topA, 0, 0, null);
                            g.drawImage(bottomA, 0, topA.getHeight(), null);
                            g.dispose();
                        } else {
                            answerImage = PDFImageExtractor.renderPageAsBufferedImage(threadDoc, topYAPage, 0, topYA - 10, 612, bottomYA+10, 72);
                        }
                    } catch (Exception e) {
                        // Handle image extraction error
                    }
                    QImage = questionImage != null ? PDFImageExtractor.convertBufferedImageToBase64(questionImage) : "";
                    AImage = answerImage != null ? PDFImageExtractor.convertBufferedImageToBase64(answerImage) : "";
                    String print = Assessment + delim + Test + delim + Domain + delim + Skill + delim + Difficulty + delim + QuestionText + delim + QuestionID + delim + QuestionAnswerChoiceA + delim + QuestionAnswerChoiceB + delim + QuestionAnswerChoiceC + delim + QuestionAnswerChoiceD + delim + QImage + delim + AImage + delim + Answer + delim + Rationale.replace("\n", "").strip();
                    print = print.replace("\n", "");
                    outputQueue.add(print + "\n");
                    String logMsg = "Question ID (" + QuestionID + ") done successfully and logged. This was question " + (i) + " out of " + (questions.length - 1) + ".";
                    logQueue.add(logMsg + "\n");
                    System.out.println(logMsg);
                } catch (Exception e) {
                    String errMsg = "Question " + i + " failed to process: " + e.getMessage();
                    logQueue.add(errMsg + "\n");
                }
            });
            // Merge results
            outputQueue.forEach(outputBuffer::append);
            logQueue.forEach(logBuffer::append);
            writer.print(outputBuffer.toString());
            writer.flush();
            writer.close();
            logBuffer.append("Processing of " + fileName + " finished on date: " + java.time.LocalDate.now() + ", at time: " + java.time.LocalTime.now() + "\n");
            logger.print(logBuffer.toString());
            logger.flush();
            logger.close();


        } catch (IOException e) {
            logger.println("Error processing PDF: " + e.getMessage());
            System.out.println("Error processing PDF: " + e.getMessage());

        }
        logger.flush();
        logger.close();
    }

}