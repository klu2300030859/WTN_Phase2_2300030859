package com.payroll.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.payroll.entity.Payslip;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Generates clean, printable A4 PDF payslips from frozen Payslip snapshots using OpenPDF.
 */
@Service
public class PayslipPdfService {

    private static final Color BRAND_DARK = new Color(30, 41, 59);     // slate-800
    private static final Color BRAND_PRIMARY = new Color(79, 70, 229); // indigo-600
    private static final Color SURFACE = new Color(248, 250, 252);     // slate-50
    private static final Color BORDER = new Color(226, 232, 240);      // slate-200
    private static final Color NET_BG = new Color(236, 253, 245);      // emerald-50
    private static final Color NET_TEXT = new Color(4, 120, 87);       // emerald-700

    public byte[] renderPayslipPdf(Payslip p) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.WHITE);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(226, 232, 240));
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, BRAND_DARK);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(100, 116, 139));
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BRAND_DARK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BRAND_DARK);
            Font netLabelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, NET_TEXT);
            Font netValueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, NET_TEXT);
            Font footerFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, new Color(148, 163, 184));

            String periodLabel = Month.of(p.getPayMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + p.getPayYear();

            // Header Banner
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{65f, 35f});
            PdfPCell brandCell = new PdfPCell();
            brandCell.setBackgroundColor(BRAND_DARK);
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.setPadding(14);
            brandCell.addElement(new Paragraph("PayFlow Payroll System", titleFont));
            brandCell.addElement(new Paragraph("Employee Salary Slip (System Generated)", subtitleFont));
            header.addCell(brandCell);

            PdfPCell periodCell = new PdfPCell();
            periodCell.setBackgroundColor(BRAND_DARK);
            periodCell.setBorder(Rectangle.NO_BORDER);
            periodCell.setPadding(14);
            periodCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph pText = new Paragraph(periodLabel, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.WHITE));
            pText.setAlignment(Element.ALIGN_RIGHT);
            periodCell.addElement(pText);
            Paragraph statusText = new Paragraph(p.isFinalized() ? "FINALIZED & LOCKED" : "DRAFT", subtitleFont);
            statusText.setAlignment(Element.ALIGN_RIGHT);
            periodCell.addElement(statusText);
            header.addCell(periodCell);
            doc.add(header);

            doc.add(spacer(12));

            // Employee Snapshot Info
            PdfPTable empTable = new PdfPTable(4);
            empTable.setWidthPercentage(100);
            empTable.setWidths(new float[]{22f, 28f, 22f, 28f});
            addInfoPair(empTable, "Employee Name", p.getEmpNameSnapshot(), labelFont, valueFont);
            addInfoPair(empTable, "Employee Code", p.getEmpCodeSnapshot(), labelFont, valueFont);
            addInfoPair(empTable, "Department", p.getDeptNameSnapshot(), labelFont, valueFont);
            addInfoPair(empTable, "Designation", p.getDesigTitleSnapshot(), labelFont, valueFont);
            addInfoPair(empTable, "Working Days", p.getWorkingDays().toPlainString(), labelFont, valueFont);
            addInfoPair(empTable, "Effective Present", p.getPresentDays().toPlainString(), labelFont, valueFont);
            addInfoPair(empTable, "Unpaid Leave (LOP)", p.getUnpaidLeaveDays().toPlainString() + " day(s)", labelFont, valueFont);
            addInfoPair(empTable, "PF Wage Basis", rs(p.getPfWageUsed()), labelFont, valueFont);
            doc.add(empTable);

            doc.add(spacer(14));

            // Earnings vs Deductions Table
            PdfPTable breakdown = new PdfPTable(2);
            breakdown.setWidthPercentage(100);
            breakdown.setWidths(new float[]{50f, 50f});

            // Left: Earnings
            PdfPTable earnings = new PdfPTable(2);
            earnings.setWidthPercentage(100);
            earnings.setWidths(new float[]{60f, 40f});
            addTableHeader(earnings, "EARNINGS", "AMOUNT", sectionFont);
            addAmountRow(earnings, "Basic Pay", rs(p.getBasicPay()), bodyFont, false);
            addAmountRow(earnings, "House Rent Allowance (HRA)", rs(p.getHra()), bodyFont, false);
            addAmountRow(earnings, "Dearness Allowance (DA)", rs(p.getDa()), bodyFont, false);
            addAmountRow(earnings, "Other Allowances", rs(p.getAllowances()), bodyFont, false);
            addAmountRow(earnings, " ", " ", bodyFont, false);
            addAmountRow(earnings, "Gross Earnings", rs(p.getGrossPay()), valueFont, true);

            // Right: Deductions (including LOP shown cleanly)
            PdfPTable deductions = new PdfPTable(2);
            deductions.setWidthPercentage(100);
            deductions.setWidths(new float[]{60f, 40f});
            addTableHeader(deductions, "DEDUCTIONS", "AMOUNT", sectionFont);
            addAmountRow(deductions, "Loss of Pay (LOP)", rs(p.getLopAmount()), bodyFont, false);
            addAmountRow(deductions, "Provident Fund (Employee)", rs(p.getEmployeePf()), bodyFont, false);
            addAmountRow(deductions, "ESI (Employee)", rs(p.getEmployeeEsi()), bodyFont, false);
            addAmountRow(deductions, "Professional Tax (PT)", rs(p.getProfessionalTax()), bodyFont, false);
            addAmountRow(deductions, "Income Tax (TDS)", rs(p.getTds()), bodyFont, false);
            BigDecimal totalOutflow = p.getLopAmount().add(p.getTotalDeductions());
            addAmountRow(deductions, "Total Deductions + LOP", rs(totalOutflow), valueFont, true);

            PdfPCell leftWrap = new PdfPCell(earnings);
            leftWrap.setBorder(Rectangle.NO_BORDER);
            leftWrap.setPaddingRight(6);
            breakdown.addCell(leftWrap);

            PdfPCell rightWrap = new PdfPCell(deductions);
            rightWrap.setBorder(Rectangle.NO_BORDER);
            rightWrap.setPaddingLeft(6);
            breakdown.addCell(rightWrap);
            doc.add(breakdown);

            doc.add(spacer(14));

            // Net Pay Box
            PdfPTable netBox = new PdfPTable(2);
            netBox.setWidthPercentage(100);
            netBox.setWidths(new float[]{65f, 35f});
            PdfPCell netLbl = new PdfPCell(new Phrase("NET PAYABLE (Gross - LOP - Employee Deductions)", netLabelFont));
            netLbl.setBackgroundColor(NET_BG);
            netLbl.setBorderColor(new Color(167, 243, 208));
            netLbl.setPadding(12);
            netLbl.setVerticalAlignment(Element.ALIGN_MIDDLE);
            netBox.addCell(netLbl);

            PdfPCell netVal = new PdfPCell(new Phrase(rs(p.getNetPay()), netValueFont));
            netVal.setBackgroundColor(NET_BG);
            netVal.setBorderColor(new Color(167, 243, 208));
            netVal.setPadding(12);
            netVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            netVal.setVerticalAlignment(Element.ALIGN_MIDDLE);
            netBox.addCell(netVal);
            doc.add(netBox);

            doc.add(spacer(14));

            // Employer Contributions (Separate Section)
            Paragraph empContribTitle = new Paragraph(
                    "Employer Contributions (Shown Separately — Not Deducted from Net Pay)",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, BRAND_PRIMARY));
            empContribTitle.setSpacingAfter(6);
            doc.add(empContribTitle);

            PdfPTable employerTable = new PdfPTable(3);
            employerTable.setWidthPercentage(100);
            addCenteredHeader(employerTable, "Employer PF", labelFont);
            addCenteredHeader(employerTable, "Employer ESI", labelFont);
            addCenteredHeader(employerTable, "Total Employer Contribution", labelFont);
            addCenteredValue(employerTable, rs(p.getEmployerPf()), valueFont);
            addCenteredValue(employerTable, rs(p.getEmployerEsi()), valueFont);
            addCenteredValue(employerTable, rs(p.getTotalEmployerContributions()), valueFont);
            doc.add(employerTable);

            doc.add(spacer(20));

            Paragraph footer = new Paragraph(
                    "This payslip is generated from an immutable payroll snapshot and requires no physical signature. "
                            + "For queries, contact HR.",
                    footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate payslip PDF.", ex);
        }
    }

    private void addInfoPair(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell l = new PdfPCell(new Phrase(label, labelFont));
        l.setBackgroundColor(SURFACE);
        l.setBorderColor(BORDER);
        l.setPadding(6);
        table.addCell(l);

        PdfPCell v = new PdfPCell(new Phrase(value != null ? value : "-", valueFont));
        v.setBorderColor(BORDER);
        v.setPadding(6);
        table.addCell(v);
    }

    private void addTableHeader(PdfPTable table, String left, String right, Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(left, font));
        c1.setBackgroundColor(SURFACE);
        c1.setBorderColor(BORDER);
        c1.setPadding(7);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(right, font));
        c2.setBackgroundColor(SURFACE);
        c2.setBorderColor(BORDER);
        c2.setPadding(7);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(c2);
    }

    private void addAmountRow(PdfPTable table, String label, String amount, Font font, boolean highlight) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setBorderColor(BORDER);
        c1.setPadding(6);
        if (highlight) c1.setBackgroundColor(SURFACE);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(amount, font));
        c2.setBorderColor(BORDER);
        c2.setPadding(6);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        if (highlight) c2.setBackgroundColor(SURFACE);
        table.addCell(c2);
    }

    private void addCenteredHeader(PdfPTable table, String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBackgroundColor(SURFACE);
        c.setBorderColor(BORDER);
        c.setPadding(6);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(c);
    }

    private void addCenteredValue(PdfPTable table, String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBorderColor(BORDER);
        c.setPadding(8);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(c);
    }

    private Paragraph spacer(float points) {
        Paragraph p = new Paragraph(" ");
        p.setLeading(points);
        return p;
    }

    private String rs(BigDecimal amount) {
        BigDecimal safe = (amount == null ? BigDecimal.ZERO : amount).setScale(2, RoundingMode.HALF_UP);
        return String.format(Locale.ENGLISH, "Rs. %,.2f", safe);
    }
}
