package com.example.chaiwalaapp.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import android.widget.Toast;

import com.example.chaiwalaapp.models.Entry;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class ExportUtils {

    public static File exportToCsv(Context context, List<Entry> entries, String fileName) {
        try {
            File dir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "ChaiCoffeeReports");
            if (!dir.exists()) dir.mkdirs();

            File file = new File(dir, fileName + ".csv");
            FileWriter writer = new FileWriter(file);
            writer.write("Date,Chai Count,Coffee Count,Total Amount,Notes,Created By\n");

            for (Entry entry : entries) {
                writer.write(String.format(Locale.getDefault(),
                        "%s,%d,%d,%.2f,%s,%s\n",
                        entry.getDate(),
                        entry.getChaiCount(),
                        entry.getCoffeeCount(),
                        entry.getTotalAmount(),
                        entry.getNotes() != null
                                ? "\"" + entry.getNotes().replace("\"", "\"\"") + "\""
                                : "",
                        entry.getCreatedByName() != null ? entry.getCreatedByName() : ""
                ));
            }

            writer.flush();
            writer.close();
            Toast.makeText(context, "CSV saved", Toast.LENGTH_SHORT).show();
            return file;
        } catch (IOException e) {
            Toast.makeText(context, "Error creating CSV: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    public static File exportToPdf(Context context, List<Entry> entries,
                                    String title, String fileName) {
        try {
            File dir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "ChaiCoffeeReports");
            if (!dir.exists()) dir.mkdirs();

            File file = new File(dir, fileName + ".pdf");
            
            PdfDocument document = new PdfDocument();
            // A4 size: 595 x 842
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = document.startPage(pageInfo);
            
            Canvas canvas = page.getCanvas();
            Paint paint = new Paint();
            
            // Title
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            paint.setTextSize(18);
            paint.setColor(Color.BLACK);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(title, 297, 50, paint);
            
            // Summary
            int totalChai = 0, totalCoffee = 0;
            double totalAmount = 0;
            for (Entry e : entries) {
                totalChai += e.getChaiCount();
                totalCoffee += e.getCoffeeCount();
                totalAmount += e.getTotalAmount();
            }
            
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
            paint.setTextSize(12);
            paint.setColor(Color.DKGRAY);
            String summary = String.format(Locale.getDefault(),
                    "Total Chai: %d  |  Total Coffee: %d  |  Total: Rs %.2f",
                    totalChai, totalCoffee, totalAmount);
            canvas.drawText(summary, 297, 80, paint);
            
            // Table Header Background
            Paint bgPaint = new Paint();
            bgPaint.setColor(Color.rgb(230, 126, 34)); // Orange like iText version
            canvas.drawRect(50, 100, 545, 130, bgPaint);
            
            // Table Header Text
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            paint.setTextSize(10);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.LEFT);
            
            int[] columnX = {55, 155, 230, 305, 400};
            String[] headers = {"Date", "Chai", "Coffee", "Amount", "Notes"};
            
            for (int i = 0; i < headers.length; i++) {
                canvas.drawText(headers[i], columnX[i], 120, paint);
            }
            
            // Table Rows
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
            paint.setColor(Color.BLACK);
            
            int yPos = 150;
            for (Entry entry : entries) {
                // Check if we need a new page
                if (yPos > 800) {
                    document.finishPage(page);
                    pageInfo = new PdfDocument.PageInfo.Builder(595, 842, document.getPages().size() + 1).create();
                    page = document.startPage(pageInfo);
                    canvas = page.getCanvas();
                    yPos = 50;
                }
                
                canvas.drawText(DateUtils.formatForDisplay(entry.getDate()), columnX[0], yPos, paint);
                canvas.drawText(String.valueOf(entry.getChaiCount()), columnX[1], yPos, paint);
                canvas.drawText(String.valueOf(entry.getCoffeeCount()), columnX[2], yPos, paint);
                canvas.drawText(String.format(Locale.getDefault(), "Rs %.2f", entry.getTotalAmount()), columnX[3], yPos, paint);
                
                String notes = entry.getNotes() != null ? entry.getNotes() : "-";
                // Simple truncation for notes if too long
                if (notes.length() > 25) {
                    notes = notes.substring(0, 22) + "...";
                }
                canvas.drawText(notes, columnX[4], yPos, paint);
                
                // Row separator
                Paint linePaint = new Paint();
                linePaint.setColor(Color.LTGRAY);
                linePaint.setStrokeWidth(1);
                canvas.drawLine(50, yPos + 10, 545, yPos + 10, linePaint);
                
                yPos += 30;
            }
            
            // Footer
            paint.setTextSize(8);
            paint.setColor(Color.GRAY);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Generated by Chai Coffee Manager", 297, yPos + 20, paint);

            document.finishPage(page);
            
            document.writeTo(new FileOutputStream(file));
            document.close();
            
            Toast.makeText(context, "PDF saved", Toast.LENGTH_SHORT).show();
            return file;
        } catch (Exception e) {
            Toast.makeText(context, "Error creating PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return null;
        }
    }
}
