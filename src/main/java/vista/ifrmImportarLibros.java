package vista;

import java.io.File;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import modelo.ItemLoteLibro;
import modelo.ResultadoLoteLibro;
import negocio.LibroNegocio;

public class ifrmImportarLibros extends javax.swing.JInternalFrame {

    private final LibroNegocio negocio = new LibroNegocio();
    private DefaultTableModel modeloPrevia;
    private File archivoSeleccionado;
    private ResultadoLoteLibro ultimaAuditoria;

    public ifrmImportarLibros() {
        initComponents();
        configurarTabla();
    }

    private void configurarTabla() {
        modeloPrevia = new DefaultTableModel(
                new String[]{"Fila", "ISBN", "Título", "Año", "Edición", "Cat.", "Ed.", "Autor", "Ejemp.", "Estante"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblVistaPrevia.setModel(modeloPrevia);
        tblVistaPrevia.getColumnModel().getColumn(0).setPreferredWidth(40);
        tblVistaPrevia.getColumnModel().getColumn(1).setPreferredWidth(130);
        tblVistaPrevia.getColumnModel().getColumn(2).setPreferredWidth(260);
        tblVistaPrevia.getColumnModel().getColumn(3).setPreferredWidth(50);
    }

    private void examinarArchivo() {
        JFileChooser chooser = new JFileChooser();
        File dirInicial = new File("D:\\PROGRAMACION APLICACIONES DE ESCRITORIO\\PA");
        if (dirInicial.exists() && dirInicial.isDirectory()) {
            chooser.setCurrentDirectory(dirInicial);
        }
        chooser.setFileFilter(new FileNameExtensionFilter("Archivos JSON (*.json)", "json"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            archivoSeleccionado = chooser.getSelectedFile();
            txtRutaArchivo.setText(archivoSeleccionado.getAbsolutePath());
            btnImportar.setEnabled(false);
            ultimaAuditoria = null;
            analizarArchivo();
        }
    }

    private void analizarArchivo() {
        if (archivoSeleccionado == null) {
            JOptionPane.showMessageDialog(this, "Primero seleccione un archivo .json.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        modeloPrevia.setRowCount(0);
        txtErrores.setText("");

        try {
            ultimaAuditoria = negocio.auditarArchivoJson(archivoSeleccionado);
            for (ItemLoteLibro item : ultimaAuditoria.getValidos()) {
                modeloPrevia.addRow(new Object[]{
                    item.getFilaOrigen(),
                    item.getIsbn(),
                    item.getTitulo(),
                    item.getAnioPublicacion(),
                    item.getEdicion() != null ? item.getEdicion() : "",
                    item.getIdCategoria(),
                    item.getIdEditorial(),
                    item.getIdAutorPrincipal(),
                    item.getCantidadEjemplares(),
                    item.getUbicacionEstante()
                });
            }

            if (ultimaAuditoria.getErrores().isEmpty()) {
                txtErrores.setText("Archivo validado sin errores. Listo para importar.");
            } else {
                txtErrores.setText(String.join(System.lineSeparator(), ultimaAuditoria.getErrores()));
            }

            btnImportar.setEnabled(ultimaAuditoria.esLoteAptoParaImportar());
            lblResumen.setText(String.format("Leídos: %d | Válidos: %d | Errores: %d",
                    ultimaAuditoria.getTotalLeidos(),
                    ultimaAuditoria.getValidos().size(),
                    ultimaAuditoria.getErrores().size()));
        } catch (Exception ex) {
            btnImportar.setEnabled(false);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error al leer JSON", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void importarLote() {
        try {
            ResultadoLoteLibro res = negocio.confirmarImportacionAtomica(ultimaAuditoria);
            btnImportar.setEnabled(false);
            String msg = String.format("Importación completada: %d libros y %d ejemplares registrados.",
                    res.getLibrosInsertados(), res.getEjemplaresInsertados());
            lblResumen.setText(msg);
            JOptionPane.showMessageDialog(this, msg, "Importación exitosa", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error al importar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiar() {
        archivoSeleccionado = null;
        ultimaAuditoria = null;
        txtRutaArchivo.setText("");
        modeloPrevia.setRowCount(0);
        txtErrores.setText("");
        btnImportar.setEnabled(false);
        lblResumen.setText("Seleccione un archivo .json para iniciar la carga.");
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        txtRutaArchivo = new javax.swing.JTextField();
        btnExaminar = new javax.swing.JButton();
        btnAnalizar = new javax.swing.JButton();
        btnImportar = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        jPanel2 = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblVistaPrevia = new javax.swing.JTable();
        jPanel3 = new javax.swing.JPanel();
        jScrollPane2 = new javax.swing.JScrollPane();
        txtErrores = new javax.swing.JTextArea();
        lblResumen = new javax.swing.JLabel();

        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);
        setResizable(true);
        setTitle("Importación Masiva de Libros");

        jPanel1.setBorder(javax.swing.BorderFactory.createTitledBorder("Archivo de carga (JSON)"));

        jLabel1.setText("Archivo:");

        txtRutaArchivo.setEditable(false);

        btnExaminar.setText("Seleccionar JSON...");
        btnExaminar.addActionListener(this::btnExaminarActionPerformed);

        btnAnalizar.setText("Analizar JSON");
        btnAnalizar.addActionListener(this::btnAnalizarActionPerformed);

        btnImportar.setText("Importar libros");
        btnImportar.setEnabled(false);
        btnImportar.addActionListener(this::btnImportarActionPerformed);

        btnLimpiar.setText("Limpiar");
        btnLimpiar.addActionListener(this::btnLimpiarActionPerformed);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txtRutaArchivo, javax.swing.GroupLayout.DEFAULT_SIZE, 320, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnExaminar)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnAnalizar)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnImportar)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnLimpiar)
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(txtRutaArchivo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnExaminar)
                    .addComponent(btnAnalizar)
                    .addComponent(btnImportar)
                    .addComponent(btnLimpiar))
                .addContainerGap(8, Short.MAX_VALUE))
        );

        jPanel2.setBorder(javax.swing.BorderFactory.createTitledBorder("Vista previa de libros a importar"));

        tblVistaPrevia.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Fila", "ISBN", "Título", "Año", "Edición", "Cat.", "Ed.", "Autor", "Ejemp.", "Estante"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.Integer.class, java.lang.String.class, java.lang.Integer.class, java.lang.Integer.class, java.lang.Integer.class, java.lang.Integer.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(tblVistaPrevia);

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane1)
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 240, Short.MAX_VALUE)
                .addContainerGap())
        );

        jPanel3.setBorder(javax.swing.BorderFactory.createTitledBorder("Observaciones de validación"));

        txtErrores.setEditable(false);
        txtErrores.setColumns(20);
        txtErrores.setRows(4);
        jScrollPane2.setViewportView(txtErrores);

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane2)
                .addContainerGap())
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        lblResumen.setText("Seleccione un archivo .json para iniciar la carga.");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblResumen, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblResumen)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnExaminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExaminarActionPerformed
        examinarArchivo();
    }//GEN-LAST:event_btnExaminarActionPerformed

    private void btnAnalizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAnalizarActionPerformed
        analizarArchivo();
    }//GEN-LAST:event_btnAnalizarActionPerformed

    private void btnImportarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImportarActionPerformed
        importarLote();
    }//GEN-LAST:event_btnImportarActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiar();
    }//GEN-LAST:event_btnLimpiarActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAnalizar;
    private javax.swing.JButton btnExaminar;
    private javax.swing.JButton btnImportar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JLabel lblResumen;
    private javax.swing.JTable tblVistaPrevia;
    private javax.swing.JTextArea txtErrores;
    private javax.swing.JTextField txtRutaArchivo;
    // End of variables declaration//GEN-END:variables
}
