package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.ClientDTO;
import com.geston_abonnement.backend.model.entity.Client;
import com.geston_abonnement.backend.repository.ClientRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ClientServiceImpl implements ClientService {
    private final ClientRepository clientRepository;
    private final AuditService auditService;

    @Override
    public List<ClientDTO> getAllClients() {
        return clientRepository.findAll().stream()
                .map(ClientDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    public List<ClientDTO> getActiveClients() {
        return clientRepository.findByStatutTrue().stream()
                .map(ClientDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    public ClientDTO getClientById(Long id) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found"));
        return ClientDTO.from(client);
    }

    @Override
    public ClientDTO createClient(ClientDTO clientDTO) {
        if (clientDTO.getEmail() != null && clientRepository.existsByEmail(clientDTO.getEmail())) {
            throw new RuntimeException("Client email already exists");
        }
        Client client = new Client();
        client.setNom(clientDTO.getNom());
        client.setAdresse(clientDTO.getAdresse());
        client.setSecteur(clientDTO.getSecteur());
        client.setPhoto(clientDTO.getPhoto());
        client.setEmail(clientDTO.getEmail());
        client.setTel(clientDTO.getTel());
        client.setStatut(clientDTO.getStatut() != null ? clientDTO.getStatut() : true);

        client = clientRepository.save(client);
        auditService.logInsert("client", client.getId(), client.getNom(), client, "Création d'un nouveau client");
        return ClientDTO.from(client);
    }

    @Override
    public ClientDTO updateClient(Long id, ClientDTO clientDTO) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found"));

        Client oldClient = new Client();
        oldClient.setNom(client.getNom());
        oldClient.setAdresse(client.getAdresse());
        oldClient.setSecteur(client.getSecteur());
        oldClient.setPhoto(client.getPhoto());
        oldClient.setEmail(client.getEmail());
        oldClient.setTel(client.getTel());
        oldClient.setStatut(client.getStatut());

        client.setNom(clientDTO.getNom());
        client.setAdresse(clientDTO.getAdresse());
        client.setSecteur(clientDTO.getSecteur());
        client.setPhoto(clientDTO.getPhoto());
        client.setEmail(clientDTO.getEmail());
        client.setTel(clientDTO.getTel());
        if (clientDTO.getStatut() != null) {
            client.setStatut(clientDTO.getStatut());
        }

        client = clientRepository.save(client);
        auditService.logUpdate("client", client.getId(), client.getNom(), oldClient, client, "Mise à jour du client");
        return ClientDTO.from(client);
    }

    @Override
    public void deleteClient(Long id) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found"));

        auditService.logDelete("client", id, client.getNom(), client, "Suppression du client");
        clientRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportClientsToPdf() {
        List<ClientDTO> clients = getAllClients();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, outputStream);

            document.open();

            // Title styling
            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            titleFont.setColor(50, 50, 50);
            Paragraph title = new Paragraph("Liste des clients", titleFont);
            title.setAlignment(Paragraph.ALIGN_CENTER);
            title.setSpacingAfter(20f);
            document.add(title);

            document.add(new Paragraph(" "));

            // Table with 8 columns as requested
            PdfPTable table = new PdfPTable(8);
            table.setWidthPercentage(100);
            table.setWidths(new float[] {
                    0.7f, // ID
                    1.5f, // Nom
                    2.5f, // Adresse
                    1.3f, // Secteur
                    2.2f, // Email
                    1.2f, // Tel
                    0.9f, // Statut
                    1.6f // Créé le
            });
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);

            // Header styling
            Font headerFont = new Font(Font.HELVETICA, 7, Font.BOLD);
            headerFont.setColor(255, 255, 255);

            addStyledPdfHeader(table, "ID", headerFont);
            addStyledPdfHeader(table, "Nom", headerFont);
            addStyledPdfHeader(table, "Adresse", headerFont);
            addStyledPdfHeader(table, "Secteur", headerFont);
            addStyledPdfHeader(table, "Email", headerFont);
            addStyledPdfHeader(table, "Tel", headerFont);
            addStyledPdfHeader(table, "Statut", headerFont);
            addStyledPdfHeader(table, "Créé le", headerFont);

            // Data rows with alternating colors
            Font dataFont = new Font(Font.HELVETICA, 7, Font.NORMAL);
            boolean alternate = false;

            for (ClientDTO client : clients) {
                Font rowFont = alternate ? new Font(Font.HELVETICA, 7, Font.NORMAL) : dataFont;
                addStyledCell(table, safe(client.getId()), rowFont, alternate);
                addStyledCell(table, safe(client.getNom()), rowFont, alternate);
                addStyledCell(table, safe(client.getAdresse()), rowFont, alternate);
                addStyledCell(table, safe(client.getSecteur()), rowFont, alternate);
                addStyledCell(table, safe(client.getEmail()), rowFont, alternate);
                addStyledCell(table, safe(client.getTel()), rowFont, alternate);
                addStyledCell(table, client.getStatut() != null && client.getStatut() ? "Actif" : "Inactif", rowFont, alternate);
                addStyledCell(table, formatDateTime(safe(client.getCreatedAt())), rowFont, alternate);
                alternate = !alternate;
            }

            document.add(table);
            document.close();
            return outputStream.toByteArray();
        } catch (DocumentException e) {
            throw new RuntimeException("Erreur lors de l'export PDF des clients", e);
        } catch (Exception e) {
            throw new RuntimeException("Erreur inattendue lors de l'export PDF des clients", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportClientsToExcel() {
        List<ClientDTO> clients = getAllClients();

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("clients");
            Row header = sheet.createRow(0);

            String[] columns = { "id", "adresse", "created_at", "email", "nom", "photo", "secteur", "statut", "tel",
                    "updated_at" };
            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;
            for (ClientDTO client : clients) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(client.getId() != null ? client.getId() : 0L);
                row.createCell(1).setCellValue(safe(client.getAdresse()));
                row.createCell(2).setCellValue(safe(client.getCreatedAt()));
                row.createCell(3).setCellValue(safe(client.getEmail()));
                row.createCell(4).setCellValue(safe(client.getNom()));
                row.createCell(5).setCellValue(safe(client.getPhoto()));
                row.createCell(6).setCellValue(safe(client.getSecteur()));
                row.createCell(7).setCellValue(client.getStatut() != null && client.getStatut() ? "true" : "false");
                row.createCell(8).setCellValue(safe(client.getTel()));
                row.createCell(9).setCellValue(safe(client.getUpdatedAt()));
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'export Excel des clients", e);
        }
    }

    private void addPdfHeader(PdfPTable table, String title) {
        PdfPCell cell = new PdfPCell(new Phrase(title));
        cell.setPadding(5f);
        table.addCell(cell);
    }

    private void addStyledPdfHeader(PdfPTable table, String title, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(title, font));
        cell.setBackgroundColor(new java.awt.Color(70, 130, 180)); // Steel blue
        cell.setPadding(8f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(java.awt.Color.WHITE);
        table.addCell(cell);
    }

    private void addStyledCell(PdfPTable table, String content, Font font, boolean alternate) {
        PdfPCell cell = new PdfPCell(new Phrase(content, font));
        if (alternate) {
            cell.setBackgroundColor(new java.awt.Color(245, 245, 245)); // Light gray
        }
        cell.setPadding(6f);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(new java.awt.Color(200, 200, 200));
        table.addCell(cell);
    }

    private String safe(Object value) {
        return value == null ? "" : value.toString();
    }
    
    private String formatDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) {
            return "";
        }
        
        // Handle ISO datetime format like "2026-02-25T09:33:35"
        if (dateTimeStr.contains("T")) {
            String[] parts = dateTimeStr.split("T");
            if (parts.length >= 2) {
                String date = parts[0];
                String time = parts[1].substring(0, Math.min(5, parts[1].length())); // Get HH:MM
                return date + " " + time;
            }
        }
        
        return dateTimeStr;
    }
}
