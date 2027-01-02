package vista;

import java.beans.Beans;
import java.beans.PropertyVetoException;
import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import modelo.SesionUsuario;
import negocio.SistemaNegocio;

public class frmMenuPrincipal extends javax.swing.JFrame {

    private final SistemaNegocio sistemaNegocio = new SistemaNegocio();
    private final SesionUsuario sesionActual;

    public frmMenuPrincipal() {
        this(null);
    }

    public frmMenuPrincipal(SesionUsuario sesionActual) {
        this.sesionActual = sesionActual;
        initComponents();
        if (!Beans.isDesignTime()) {
            aplicarPermisosPorRol();
            actualizarEstadoConexion();
        }
    }

    private void aplicarPermisosPorRol() {
        if (sesionActual == null) {
            lblSesion.setText("Sesión: Modo vista");
            return;
        }

        lblSesion.setText("Sesión: " + sesionActual.getNombreCompleto() + " [" + sesionActual.getRol() + "]");

        if (sesionActual.esAdmin()) {
            mnuiCategorias.setVisible(true);
            mnuiEditoriales.setVisible(true);
            mnuiAutores.setVisible(true);
            mnuiCatalogoLibros.setVisible(true);
            mnuiMantenimientoLibros.setVisible(true);   
            mnuiControlEjemplares.setVisible(true);     
            sepImportacion.setVisible(true);
            mnuiImportarJson.setVisible(true);
            mnuCirculacion.setVisible(true);
            mnuiProbarBd.setVisible(true);
        } else if (sesionActual.esBibliotecario()) {
            mnuiCategorias.setVisible(false);
            mnuiEditoriales.setVisible(false);
            mnuiAutores.setVisible(false);
            mnuiCatalogoLibros.setVisible(true);
            mnuiMantenimientoLibros.setVisible(false);  
            mnuiControlEjemplares.setVisible(true);    
            sepImportacion.setVisible(false);
            mnuiImportarJson.setVisible(false);
            mnuCirculacion.setVisible(true);
            mnuiProbarBd.setVisible(false);
        } else {
            mnuiCategorias.setVisible(false);
            mnuiEditoriales.setVisible(false);
            mnuiAutores.setVisible(false);
            mnuiCatalogoLibros.setVisible(true);
            mnuiMantenimientoLibros.setVisible(false);  
            mnuiControlEjemplares.setVisible(false);   
            sepImportacion.setVisible(false);
            mnuiImportarJson.setVisible(false);
            mnuCirculacion.setVisible(false);
            mnuiProbarBd.setVisible(false);
            abrirVentanaUnica(ifrmCatalogoLibros.class);
        }
    }

    private <T extends JInternalFrame> void abrirVentanaUnica(Class<T> claseVentana) {
        for (JInternalFrame abierta : dpEscritorio.getAllFrames()) {
            if (claseVentana.isInstance(abierta)) {
                try {
                    abierta.setIcon(false);
                    abierta.setSelected(true);
                } catch (PropertyVetoException ignored) {
                }
                abierta.toFront();
                return;
            }
        }
        try {
            T nueva = claseVentana.getDeclaredConstructor().newInstance();
            dpEscritorio.add(nueva);
            nueva.setVisible(true);
            nueva.setSelected(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir la ventana: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarEstadoConexion() {
        try {
            lblEstadoConexion.setText("Base de datos: " + sistemaNegocio.verificarConexion());
        } catch (Exception ex) {
            lblEstadoConexion.setText("Sin conexión a la base de datos: " + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        dpEscritorio = new javax.swing.JDesktopPane();
        pnlEstado = new javax.swing.JPanel();
        lblSesion = new javax.swing.JLabel();
        lblEstadoConexion = new javax.swing.JLabel();
        mbPrincipal = new javax.swing.JMenuBar();
        mnuCatalogo = new javax.swing.JMenu();
        mnuiCategorias = new javax.swing.JMenuItem();
        mnuiEditoriales = new javax.swing.JMenuItem();
        mnuiAutores = new javax.swing.JMenuItem();
        mnuiCatalogoLibros = new javax.swing.JMenuItem();
        mnuiMantenimientoLibros = new javax.swing.JMenuItem();
        mnuiControlEjemplares = new javax.swing.JMenuItem();
        sepImportacion = new javax.swing.JPopupMenu.Separator();
        mnuiImportarJson = new javax.swing.JMenuItem();
        mnuCirculacion = new javax.swing.JMenu();
        mnuiReservas = new javax.swing.JMenuItem();
        mnuiPrestamos = new javax.swing.JMenuItem();
        mnuiMultas = new javax.swing.JMenuItem();
        mnuSistema = new javax.swing.JMenu();
        mnuiProbarBd = new javax.swing.JMenuItem();
        mnuiCerrarSesion = new javax.swing.JMenuItem();
        sepSalida = new javax.swing.JPopupMenu.Separator();
        mnuiSalir = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("SGRAL - Sistema de Gestión de Reservación y Alquiler de Libros");

        javax.swing.GroupLayout dpEscritorioLayout = new javax.swing.GroupLayout(dpEscritorio);
        dpEscritorio.setLayout(dpEscritorioLayout);
        dpEscritorioLayout.setHorizontalGroup(
            dpEscritorioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 980, Short.MAX_VALUE)
        );
        dpEscritorioLayout.setVerticalGroup(
            dpEscritorioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 545, Short.MAX_VALUE)
        );

        lblSesion.setText("Sesión: sin autenticar");

        lblEstadoConexion.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblEstadoConexion.setText("Base de datos: verificando conexión...");

        javax.swing.GroupLayout pnlEstadoLayout = new javax.swing.GroupLayout(pnlEstado);
        pnlEstado.setLayout(pnlEstadoLayout);
        pnlEstadoLayout.setHorizontalGroup(
            pnlEstadoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEstadoLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblSesion, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(lblEstadoConexion, javax.swing.GroupLayout.DEFAULT_SIZE, 684, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlEstadoLayout.setVerticalGroup(
            pnlEstadoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEstadoLayout.createSequentialGroup()
                .addGap(4, 4, 4)
                .addGroup(pnlEstadoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSesion)
                    .addComponent(lblEstadoConexion))
                .addGap(4, 4, 4))
        );

        mnuCatalogo.setText("Catálogo");

        mnuiCategorias.setText("Categorías");
        mnuiCategorias.addActionListener(this::mnuiCategoriasActionPerformed);
        mnuCatalogo.add(mnuiCategorias);

        mnuiEditoriales.setText("Editoriales");
        mnuiEditoriales.addActionListener(this::mnuiEditorialesActionPerformed);
        mnuCatalogo.add(mnuiEditoriales);

        mnuiAutores.setText("Autores");
        mnuiAutores.addActionListener(this::mnuiAutoresActionPerformed);
        mnuCatalogo.add(mnuiAutores);

        mnuiCatalogoLibros.setText("Catálogo de Libros");
        mnuiCatalogoLibros.addActionListener(this::mnuiCatalogoLibrosActionPerformed);
        mnuCatalogo.add(mnuiCatalogoLibros);

        mnuiMantenimientoLibros.setText("Mantenimiento de Libros");
        mnuiMantenimientoLibros.addActionListener(this::mnuiMantenimientoLibrosActionPerformed);
        mnuCatalogo.add(mnuiMantenimientoLibros);

        mnuiControlEjemplares.setText("Control de Ejemplares");
        mnuiControlEjemplares.addActionListener(this::mnuiControlEjemplaresActionPerformed);
        mnuCatalogo.add(mnuiControlEjemplares);
        mnuCatalogo.add(sepImportacion);

        mnuiImportarJson.setText("Importar Libros desde JSON");
        mnuiImportarJson.addActionListener(this::mnuiImportarJsonActionPerformed);
        mnuCatalogo.add(mnuiImportarJson);

        mbPrincipal.add(mnuCatalogo);

        mnuCirculacion.setText("Circulación");

        mnuiReservas.setText("Reservas (Próximamente)");
        mnuiReservas.setEnabled(false);
        mnuCirculacion.add(mnuiReservas);

        mnuiPrestamos.setText("Préstamos y Devoluciones (Próximamente)");
        mnuiPrestamos.setEnabled(false);
        mnuCirculacion.add(mnuiPrestamos);

        mnuiMultas.setText("Multas (Próximamente)");
        mnuiMultas.setEnabled(false);
        mnuCirculacion.add(mnuiMultas);

        mbPrincipal.add(mnuCirculacion);

        mnuSistema.setText("Sistema");

        mnuiProbarBd.setText("Verificar conexión");
        mnuiProbarBd.addActionListener(this::mnuiProbarBdActionPerformed);
        mnuSistema.add(mnuiProbarBd);

        mnuiCerrarSesion.setText("Cerrar sesión");
        mnuiCerrarSesion.addActionListener(this::mnuiCerrarSesionActionPerformed);
        mnuSistema.add(mnuiCerrarSesion);
        mnuSistema.add(sepSalida);

        mnuiSalir.setText("Salir");
        mnuiSalir.addActionListener(this::mnuiSalirActionPerformed);
        mnuSistema.add(mnuiSalir);

        mbPrincipal.add(mnuSistema);

        setJMenuBar(mbPrincipal);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlEstado, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(dpEscritorio, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(dpEscritorio)
                .addGap(0, 0, 0)
                .addComponent(pnlEstado, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void mnuiCategoriasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiCategoriasActionPerformed
        abrirVentanaUnica(ifrmCategoria.class);
    }//GEN-LAST:event_mnuiCategoriasActionPerformed

    private void mnuiEditorialesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiEditorialesActionPerformed
        abrirVentanaUnica(ifrmEditorial.class);
    }//GEN-LAST:event_mnuiEditorialesActionPerformed

    private void mnuiAutoresActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiAutoresActionPerformed
        abrirVentanaUnica(ifrmAutor.class);
    }//GEN-LAST:event_mnuiAutoresActionPerformed

    private void mnuiCatalogoLibrosActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiCatalogoLibrosActionPerformed
        abrirVentanaUnica(ifrmCatalogoLibros.class);
    }//GEN-LAST:event_mnuiCatalogoLibrosActionPerformed

    private void mnuiImportarJsonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiImportarJsonActionPerformed
        abrirVentanaUnica(ifrmImportarLibros.class);
    }//GEN-LAST:event_mnuiImportarJsonActionPerformed

    private void mnuiProbarBdActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiProbarBdActionPerformed
        actualizarEstadoConexion();
        JOptionPane.showMessageDialog(this, lblEstadoConexion.getText(),
                "Estado de Base de Datos", JOptionPane.INFORMATION_MESSAGE);
    }//GEN-LAST:event_mnuiProbarBdActionPerformed

    private void mnuiCerrarSesionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiCerrarSesionActionPerformed
        frmLogin login = new frmLogin();
        login.setVisible(true);
        dispose();
    }//GEN-LAST:event_mnuiCerrarSesionActionPerformed

    private void mnuiSalirActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiSalirActionPerformed
        dispose();
    }//GEN-LAST:event_mnuiSalirActionPerformed

    private void mnuiMantenimientoLibrosActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiMantenimientoLibrosActionPerformed
        abrirVentanaUnica(ifrmMantenimientoLibros.class);
    }//GEN-LAST:event_mnuiMantenimientoLibrosActionPerformed

    private void mnuiControlEjemplaresActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnuiControlEjemplaresActionPerformed
       abrirVentanaUnica(ifrmEjemplares.class);
    }//GEN-LAST:event_mnuiControlEjemplaresActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        try {
            javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored) {
        }

        java.awt.EventQueue.invokeLater(() -> new frmMenuPrincipal().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JDesktopPane dpEscritorio;
    private javax.swing.JLabel lblEstadoConexion;
    private javax.swing.JLabel lblSesion;
    private javax.swing.JMenuBar mbPrincipal;
    private javax.swing.JMenu mnuCatalogo;
    private javax.swing.JMenu mnuCirculacion;
    private javax.swing.JMenu mnuSistema;
    private javax.swing.JMenuItem mnuiAutores;
    private javax.swing.JMenuItem mnuiCatalogoLibros;
    private javax.swing.JMenuItem mnuiCategorias;
    private javax.swing.JMenuItem mnuiCerrarSesion;
    private javax.swing.JMenuItem mnuiControlEjemplares;
    private javax.swing.JMenuItem mnuiEditoriales;
    private javax.swing.JMenuItem mnuiImportarJson;
    private javax.swing.JMenuItem mnuiMantenimientoLibros;
    private javax.swing.JMenuItem mnuiMultas;
    private javax.swing.JMenuItem mnuiPrestamos;
    private javax.swing.JMenuItem mnuiProbarBd;
    private javax.swing.JMenuItem mnuiReservas;
    private javax.swing.JMenuItem mnuiSalir;
    private javax.swing.JPanel pnlEstado;
    private javax.swing.JPopupMenu.Separator sepImportacion;
    private javax.swing.JPopupMenu.Separator sepSalida;
    // End of variables declaration//GEN-END:variables
}
