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

        try (PDDocument document = Loader.loadPDF(new File(filePath))) {
            // Extract text from the entire document
            PDFTextStripper pdfStripper = new PDFTextStripper();
            String text = pdfStripper.getText(document);
            text = text.replace("ID: ", "");
            String[] questions = text.split("Question ID ");
            //System.out.println(Arrays.toString(questions));
            // Buffer output and log messages
            StringBuilder outputBuffer = new StringBuilder();
            StringBuilder logBuffer = new StringBuilder();
            int previousPage = 1;
            for (int i = 1; i < questions.length; i++) {
                try {
                    String currQ = questions[i];
                    String Test, Domain, Skill, Difficulty, QuestionText, QuestionID, QuestionAnswerChoiceA, QuestionAnswerChoiceB, QuestionAnswerChoiceC, QuestionAnswerChoiceD, Image, QImage, Answer, Rationale, Assessment, AImage;
                    questions[i] = questions[i].substring(questions[i].indexOf("\n"));

                    QuestionID = questions[i].substring(0, questions[i].indexOf("\n", 1)).replace("\n", " ").strip();
                    //System.out.println(QuestionID);
                    questions[i] = questions[i].substring(questions[i].indexOf("\n", 1));

                    QuestionText = questions[i].substring(0, questions[i].indexOf("\nA. ", 1)).replace("\n", " ").strip();
                    //System.out.println(QuestionText);

                    Assessment = questions[i].substring(questions[i].indexOf("Assessment\n") + 10, questions[i].indexOf("\nTest", 1)).replace("\n", " ").strip();


                    Test = questions[i].substring(questions[i].indexOf("Test\n") + 5, questions[i].indexOf("\nDomain", 1)).replace("\n", " ").strip();
                    //System.out.println(Test);
                    //questions[i]=questions[i].substring(questions[i].indexOf("Domain", 1));
                    //questions[i]=questions[i].substring(questions[i].indexOf("\n", 1));

                    Domain = questions[i].substring(questions[i].indexOf("Domain\n") + 7, questions[i].indexOf("\nSkill", 1)).replace("\n", " ").strip();
                    //System.out.println(Domain);
                    //questions[i]=questions[i].substring(questions[i].indexOf("Skill", 1));
                    //questions[i]=questions[i].substring(questions[i].indexOf("\n", 1));

                    //System.out.println(questions[i]);

                    Skill = questions[i].substring(questions[i].indexOf("Skill\n") + 6, questions[i].indexOf("\nDifficulty", 1)).replace("\n", " ").strip();
                    //System.out.println(Skill);
                    // questions[i]=questions[i].substring(questions[i].indexOf("Difficulty", 1));
                    //questions[i]=questions[i].substring(questions[i].indexOf("\n"));


                    Difficulty = questions[i].substring(questions[i].indexOf("Question Difficulty:") + 20, questions[i].indexOf("\n", questions[i].indexOf("Question Difficulty:") + 20)).replace("\n", " ").strip();
                    //System.out.println(Difficulty);

                    questions[i] = questions[i].substring(0, questions[i].indexOf("Assessment\n")) + questions[i].substring(questions[i].indexOf("Difficulty\n") + 10);

                    Answer = questions[i].substring(questions[i].indexOf("Correct Answer:") + 16, questions[i].indexOf("\n", questions[i].indexOf("Correct Answer:") + 16)).replace("\n", " ").strip();
                    Rationale = questions[i].substring(questions[i].indexOf("Rationale\n") + 9, questions[i].indexOf("Question Difficulty") - 1);

                    questions[i] = questions[i].substring(0, questions[i].indexOf(QuestionID, 5));
                    //currQ = questions[i];

                    if (questions[i].contains("A. ")) {

                        int indexA = questions[i].indexOf("A. ");
                        int indexB = questions[i].indexOf("\nB. ", indexA + 3);
                        int indexC = questions[i].indexOf("\nC. ", indexB + 3);
                        int indexD = questions[i].indexOf("\nD. ", indexC + 3);

                        if (indexA != -1 && indexB != -1 && indexC != -1 && indexD != -1) {
                            QuestionAnswerChoiceA = questions[i].substring(indexA + 3, indexB).replace("\n", " ").strip();
                            QuestionAnswerChoiceB = questions[i].substring(indexB + 3, indexC).replace("\n", " ").strip();
                            QuestionAnswerChoiceC = questions[i].substring(indexC + 3, indexD).replace("\n", " ").strip();

                            int nextBreak = questions[i].indexOf("\u00A0", indexD + 3);
                            if (nextBreak != -1) {
                                QuestionAnswerChoiceD = questions[i].substring(indexD + 3, nextBreak).replace("\n", " ").strip();
                            } else {
                                int nextNewline = questions[i].indexOf("\n", indexD + 3);
                                QuestionAnswerChoiceD = questions[i].substring(indexD + 3, nextNewline).replace("\n", " ").strip();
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

                    System.out.println("Question ID (" + QuestionID + ") Text Complete.");


                    BufferedImage topQ;
                    BufferedImage bottomQ;
                    BufferedImage questionImage;
                    BufferedImage topA;
                    BufferedImage bottomA;
                    BufferedImage answerImage;


                    // Cache page numbers to avoid redundant PDF scans
                    int pageTopQ = PDFImageExtractor.textOnWhatPage(document, "ID: " + QuestionID, previousPage);
                    previousPage=pageTopQ;
                    int pageBottomQ = PDFImageExtractor.textOnWhatPage(document, QuestionID + " Ans", pageTopQ);
                    int topYQ = (int) PDFTextLocator.GetCoordinates(document, "ID: " + QuestionID, pageTopQ);
                    int bottomYQ = (int) PDFTextLocator.GetCoordinates(document, QuestionID + " Ans", pageBottomQ);
                    boolean differentPage = pageTopQ != pageBottomQ;
                    if (differentPage) {
                        topQ = PDFImageExtractor.renderPageAsBufferedImage(document, pageTopQ, 0, topYQ - 10, 612, 0, 72);
                        bottomQ = PDFImageExtractor.renderPageAsBufferedImage(document, pageBottomQ, 0, 792, 612, bottomYQ + 20, 72);
                        questionImage = new BufferedImage(topQ.getWidth(), topQ.getHeight() + bottomQ.getHeight(), BufferedImage.TYPE_INT_RGB);
                        Graphics2D g = questionImage.createGraphics();
                        g.drawImage(topQ, 0, 0, null);
                        g.drawImage(bottomQ, 0, topQ.getHeight(), null);
                        g.dispose();
                    } else {
                        questionImage = PDFImageExtractor.renderPageAsBufferedImage(document, pageTopQ, 0, topYQ - 10, 612, bottomYQ + 20, 72);
                        bottomQ = null;
                    }



                    int topYAPage = PDFImageExtractor.textOnWhatPage(document, "Rationale", pageBottomQ);
                    int topYA = (int) PDFTextLocator.GetCoordinates(document, "Rationale", topYAPage);
                    int bottomYAPage = PDFImageExtractor.textOnWhatPage(document, "Question Difficulty", topYAPage);
                    int bottomYA = (int) PDFTextLocator.GetCoordinates(document, "Question Difficulty", bottomYAPage);
                    boolean differentPageA = topYAPage != bottomYAPage;
                    if (differentPageA) {
                        topA = PDFImageExtractor.renderPageAsBufferedImage(document, pageBottomQ, 0, topYA - 10, 612, 0, 72);
                        bottomA = PDFImageExtractor.renderPageAsBufferedImage(document, bottomYAPage, 0, 792, 612, bottomYA+10, 72);
                        answerImage = new BufferedImage(topA.getWidth(), topA.getHeight() + bottomA.getHeight(), BufferedImage.TYPE_INT_RGB);
                        Graphics2D g = answerImage.createGraphics();
                        g.drawImage(topA, 0, 0, null);
                        g.drawImage(bottomA, 0, topA.getHeight(), null);
                        g.dispose();
                    } else {
                        answerImage = PDFImageExtractor.renderPageAsBufferedImage(document, topYAPage, 0, topYA - 10, 612, bottomYA+10, 72);
                        bottomQ = null;
                    }



                    //Image =  PDFImageExtractor.extractImage(filePath, i);
                    int page = PDFImageExtractor.textOnWhatPage(filePath, QuestionID);
                    QImage = PDFImageExtractor.convertBufferedImageToBase64(questionImage);
                    AImage = PDFImageExtractor.convertBufferedImageToBase64(answerImage);
                    String print = Assessment + delim + Test + delim + Domain + delim + Skill + delim + Difficulty + delim + QuestionText + delim + QuestionID + delim + QuestionAnswerChoiceA + delim + QuestionAnswerChoiceB + delim + QuestionAnswerChoiceC + delim + QuestionAnswerChoiceD + delim + QImage + delim + AImage + delim + Answer + delim + Rationale.replace("\n", "").strip();
                    print = print.replace("\n", "");
                    outputBuffer.append(print).append("\n");
                    String logMsg = "Question ID (" + QuestionID + ") done successfully and logged. This was question " + (i) + " out of " + (questions.length - 1) + ".";
                    System.out.println(logMsg);
                    logBuffer.append(logMsg).append("\n");
                    logBuffer.append("Question ID (" + QuestionID + ") done successfully and logged.\n");
                } catch (Exception e) {
                    String errMsg = "Question " + i + " failed to process: " + e.getMessage();
                    System.out.println(errMsg);
                    logBuffer.append(errMsg).append("\n");
                }
            }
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