package vistas;

import conexion.Conexion2;
import javax.swing.JOptionPane;

public class JF_Login extends javax.swing.JFrame {

    private Conexion2 cnx;

    // Datos del usuario que inició sesión (las demás ventanas los pueden usar)
    public static String idUsuarioActual;
    public static String nombreUsuarioActual;
    public static String rolActual;

    // Intentos fallidos de inicio de sesión (al tercero se cierra el sistema)
    private int intentos = 0;

    public JF_Login() {

        initComponents();

        cnx = new Conexion2();
        if (cnx.conectar("localhost", "nutrivida", "root", "") == 0) {
            JOptionPane.showMessageDialog(this, "Sin conexión a la base de datos");
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlFondo = new javax.swing.JPanel();
        pnlEncabezado = new javax.swing.JPanel();
        lblLogo = new javax.swing.JLabel();
        lblIniciar = new javax.swing.JLabel();
        lblUsuario = new javax.swing.JLabel();
        txtUsuario = new javax.swing.JTextField();
        lblContrasena = new javax.swing.JLabel();
        txtContrasena = new javax.swing.JPasswordField();
        btnIngresar = new javax.swing.JButton();
        btnSalir = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("NutriVida - Iniciar sesión");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(440, 500));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblLogo.setFont(new java.awt.Font("Segoe UI", 1, 40)); // NOI18N
        lblLogo.setForeground(new java.awt.Color(255, 255, 255));
        lblLogo.setText("NutriVida");
        lblLogo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        pnlEncabezado.add(lblLogo);
        lblLogo.setBounds(0, 40, 440, 55);

        lblIniciar.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblIniciar.setForeground(new java.awt.Color(255, 255, 255));
        lblIniciar.setText("Iniciar sesión");
        lblIniciar.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        pnlEncabezado.add(lblIniciar);
        lblIniciar.setBounds(0, 140, 440, 25);

        pnlFondo.add(pnlEncabezado);
        pnlEncabezado.setBounds(0, 0, 440, 190);

        lblUsuario.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblUsuario.setForeground(new java.awt.Color(51, 51, 51));
        lblUsuario.setText("Usuario");
        pnlFondo.add(lblUsuario);
        lblUsuario.setBounds(60, 215, 320, 20);

        txtUsuario.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlFondo.add(txtUsuario);
        txtUsuario.setBounds(60, 237, 320, 35);

        lblContrasena.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblContrasena.setForeground(new java.awt.Color(51, 51, 51));
        lblContrasena.setText("Contraseña");
        pnlFondo.add(lblContrasena);
        lblContrasena.setBounds(60, 285, 320, 20);

        txtContrasena.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtContrasena.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtContrasenaActionPerformed(evt);
            }
        });
        pnlFondo.add(txtContrasena);
        txtContrasena.setBounds(60, 307, 320, 35);

        btnIngresar.setBackground(new java.awt.Color(69, 39, 105));
        btnIngresar.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        btnIngresar.setForeground(new java.awt.Color(255, 255, 255));
        btnIngresar.setText("Ingresar");
        btnIngresar.setFocusPainted(false);
        btnIngresar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnIngresarActionPerformed(evt);
            }
        });
        pnlFondo.add(btnIngresar);
        btnIngresar.setBounds(60, 375, 320, 42);

        btnSalir.setBackground(new java.awt.Color(117, 117, 117));
        btnSalir.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSalir.setForeground(new java.awt.Color(255, 255, 255));
        btnSalir.setText("Salir");
        btnSalir.setFocusPainted(false);
        btnSalir.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSalirActionPerformed(evt);
            }
        });
        pnlFondo.add(btnSalir);
        btnSalir.setBounds(60, 427, 320, 36);

        getContentPane().add(pnlFondo, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnIngresarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnIngresarActionPerformed
        String usuario = txtUsuario.getText().trim();
        String contrasena = new String(txtContrasena.getPassword());

        // 1. Checar  que no estén vacíos
        if (usuario.equals("") || contrasena.equals("")) {
            JOptionPane.showMessageDialog(this, "Escribe tu usuario y contraseña");
            return;
        }

        // 2. No se permiten comillas simples para que nadie pueda alterar la consulta (inyección SQL), es decir 1 == 1 
        if (usuario.contains("'") || contrasena.contains("'")) {
            JOptionPane.showMessageDialog(this, "El usuario y la contraseña no pueden llevar comillas");
            return;
        }

        // 3. Consulta con JOIN: busca el usuario y trae el nombre de su rol
        String consulta = "SELECT roles.nombre FROM usuarios "
                + "INNER JOIN roles ON roles.id_rol = usuarios.id_rol "
                + "WHERE usuarios.usuario = '" + usuario + "' "
                + "AND usuarios.contrasena = '" + contrasena + "' "
                + "AND usuarios.estado = 'Activo'";
        String rol = cnx.obtenerDato(consulta);

        // 4. Si no regresó nada, los datos están mal o el usuario está inactivo
        if (rol.equals("")) {
            intentos = intentos + 1;
            if (intentos == 3) {
                JOptionPane.showMessageDialog(this, "Fallaste 3 intentos, el sistema se cerrará");
                System.exit(0);
            }
            JOptionPane.showMessageDialog(this, "Usuario o contraseña incorrectos\nTe quedan " + (3 - intentos) + " intentos");
            txtContrasena.setText("");
            return;
        }

        // 5. Guardar los datos del usuario para usarlos en otras ventanas
        idUsuarioActual = cnx.buscarDato("usuarios", "id_usuario", "usuario", usuario);
        nombreUsuarioActual = cnx.buscarDato("usuarios", "nombre", "usuario", usuario);
        rolActual = rol;
        JOptionPane.showMessageDialog(this, "Bienvenido(a) " + nombreUsuarioActual);

        // 6. Abrir el menú según el rol
        if (rol.equals("Administrador")) {
            
            new JF_MenuAdministrador().setVisible(true);
        } 
        else if (rol.equals("Paciente")) {
            
            // El paciente se busca por su id_usuario en la tabla pacientes
            String idPaciente = cnx.buscarDato("pacientes", "id_paciente", "id_usuario", idUsuarioActual);
            new JF_MenuPaciente(idPaciente).setVisible(true);
        } 
        else {
            new JF_MenuNutriologo().setVisible(true);
        }
        this.dispose();
    }//GEN-LAST:event_btnIngresarActionPerformed

    private void btnSalirActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSalirActionPerformed
        System.exit(0);
    }//GEN-LAST:event_btnSalirActionPerformed

    private void txtContrasenaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtContrasenaActionPerformed
        // Al presionar Enter en la contraseña hace lo mismo que el botón Ingresar
        btnIngresar.doClick();
    }//GEN-LAST:event_txtContrasenaActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(JF_Login.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Login().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnIngresar;
    private javax.swing.JButton btnSalir;
    private javax.swing.JLabel lblContrasena;
    private javax.swing.JLabel lblIniciar;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblUsuario;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JPasswordField txtContrasena;
    private javax.swing.JTextField txtUsuario;
    // End of variables declaration//GEN-END:variables
}
