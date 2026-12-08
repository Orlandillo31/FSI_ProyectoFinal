package vistas;

import conexion.Conexion2;
import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.swing.ImageIcon;
import java.awt.Image;
import javax.swing.JOptionPane;

/**
 * Administración de usuarios del sistema (consultar, insertar, actualizar y
 * eliminar).
 */
public class JF_Usuarios extends javax.swing.JFrame {

    /**
     * Archivo de imagen seleccionado (para guardarlo en la columna BLOB de la
     * BD).
     */
    private java.io.File archivoImagen;
    private Conexion2 cnx;
    private boolean fotoQuitada = false;
    private String numeroConsecutivo = "001";

    public JF_Usuarios() {
        initComponents();

        cnx = new Conexion2();
        if (cnx.conectar("localhost", "nutrivida", "root", "") == 0) {
            JOptionPane.showMessageDialog(this, "Sin conexión a la base de datos");
        }
        cargarTabla("");
        nuevoRegistro();

    }

    // Activa o desactiva la caja de cédula según el rol elegido
    public void actualizarEstadoCedula() {
        String rol = cmbRol.getSelectedItem().toString();
        if (rol.equals("Nutriólogo")) {
            txtCedula.setEnabled(true);
        } else {
            txtCedula.setEnabled(false);
            txtCedula.setText("");
        }
    }

    public void calcularConsecutivo() {
        String maxStr = cnx.obtenerDato("SELECT IFNULL(MAX(CAST(SUBSTRING(id_usuario, 5) AS UNSIGNED)), 0) FROM usuarios");
        int numero = 1;
        if (!maxStr.equals("")) {
            numero = Integer.parseInt(maxStr) + 1;
        }
        String numTexto = "" + numero;
        while (numTexto.length() < 3) {
            numTexto = "0" + numTexto;
        }
        numeroConsecutivo = numTexto;
    }

    public void actualizarIdEnVivo() {
        if (tblTabla.getSelectedRow() != -1) {
            return;
        }

        String nom = txtNombre.getText().trim().toUpperCase();
        String ape = txtApellidos.getText().trim().toUpperCase();

        char l1 = 'U';
        char l2 = 'S';
        char l3 = 'R';

        if (nom.length() > 0) {
            l1 = nom.charAt(0);
        }
        if (ape.length() > 0) {
            l2 = ape.charAt(0);
            int espacio = ape.indexOf(" ");
            if (espacio != -1 && espacio + 1 < ape.length()) {
                l3 = ape.charAt(espacio + 1);
            }
        }

        txtIdUsuario.setText("" + l1 + l2 + l3 + "-" + numeroConsecutivo);
    }

    // Convierte el nombre del rol a su ID de la base de datos
    public String obtenerIdRol() {
        String rol = cmbRol.getSelectedItem().toString();
        if (rol.equals("Administrador")) {
            return "ADM-01";
        } else if (rol.equals("Nutriólogo")) {
            return "NUT-02";
        } else {
            return "PAC-04";
        }
    }

    // Llena la tabla usando el método entablar de Conexion2
    public void cargarTabla(String buscar) {
        String sql = "SELECT id_usuario AS ID, nombre AS Nombre, apellidos AS Apellidos, "
                + "usuario AS Usuario, rol AS Rol, estado AS Estado "
                + "FROM usuarios_publica ";

        if (!buscar.equals("")) {
            sql = sql + "WHERE nombre LIKE '%" + buscar + "%' "
                    + "OR apellidos LIKE '%" + buscar + "%' "
                    + "OR usuario LIKE '%" + buscar + "%' ";
        }

        sql = sql + "ORDER BY id_usuario";
        cnx.entablar(sql, tblTabla, 12, 22, 24, 16, 14, 12);
    }

    // Al dar clic en una fila, pasa los datos a las cajas de texto
    public void seleccionarFila() {
        int fila = tblTabla.getSelectedRow();
        if (fila == -1) {
            return;
        }

        String id = tblTabla.getValueAt(fila, 0).toString();
        String sql = "SELECT u.*, r.nombre AS nombre_rol FROM usuarios u "
                + "INNER JOIN roles r ON u.id_rol = r.id_rol "
                + "WHERE u.id_usuario = ?";

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                txtIdUsuario.setText(rs.getString("id_usuario"));
                txtNombre.setText(rs.getString("nombre"));
                txtApellidos.setText(rs.getString("apellidos"));
                txtCorreo.setText(rs.getString("correo"));
                txtTelefono.setText(rs.getString("telefono"));
                txtUsuario.setText(rs.getString("usuario"));
                txtContrasena.setText(rs.getString("contrasena"));
                cmbRol.setSelectedItem(rs.getString("nombre_rol"));
                cmbEstado.setSelectedItem(rs.getString("estado"));
                txtCedula.setText(rs.getString("cedula_profesional"));
                actualizarEstadoCedula();

                archivoImagen = null;
                fotoQuitada = false;
                byte[] fotoBytes = rs.getBytes("foto");
                if (fotoBytes != null) {
                    ImageIcon icono = new ImageIcon(fotoBytes);
                    Image img = icono.getImage().getScaledInstance(lblFoto.getWidth(), lblFoto.getHeight(), Image.SCALE_SMOOTH);
                    lblFoto.setText("");
                    lblFoto.setIcon(new ImageIcon(img));
                } else {
                    lblFoto.setIcon(null);
                    lblFoto.setText("Sin foto");
                }
            }
            rs.close();
            ps.close();
            cn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al seleccionar usuario: " + e.getMessage());
        }
    }

    // Prepara el formulario para un registro nuevo
    public void nuevoRegistro() {
        limpiarCampos();
        calcularConsecutivo();
        actualizarIdEnVivo();
        txtNombre.requestFocus();
    }

    // Limpia todas las cajas de texto y combos
    public void limpiarCampos() {
        txtIdUsuario.setText("");
        txtNombre.setText("");
        txtApellidos.setText("");
        txtCorreo.setText("");
        txtTelefono.setText("");
        txtUsuario.setText("");
        txtContrasena.setText("");
        cmbRol.setSelectedIndex(0);
        cmbEstado.setSelectedIndex(0);
        txtCedula.setText("");
        actualizarEstadoCedula();
        quitarImagen();
        fotoQuitada = false;
        tblTabla.clearSelection();
    }

    // Revisa que no haya campos obligatorios vacíos
    public boolean validarCampos() {
        String pass = new String(txtContrasena.getPassword());
        if (txtNombre.getText().trim().equals("")
                || txtApellidos.getText().trim().equals("")
                || txtCorreo.getText().trim().equals("")
                || txtUsuario.getText().trim().equals("")
                || pass.trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Por favor llena Nombre, Apellidos, Correo, Usuario y Contraseña.");
            return false;
        }
        return true;
    }

    // Guarda un nuevo usuario en la base de datos (y en pacientes si el rol es Paciente)
    public void guardarUsuario() {
        if (!validarCampos()) {
            return;
        }

        String nombre = txtNombre.getText().trim();
        String apellidos = txtApellidos.getText().trim();
        String id = txtIdUsuario.getText().trim();
        String idRol = obtenerIdRol();
        String correo = txtCorreo.getText().trim();
        String telefono = txtTelefono.getText().trim();
        String usuario = txtUsuario.getText().trim();
        String pass = new String(txtContrasena.getPassword()).trim();
        String estado = cmbEstado.getSelectedItem().toString();
        String cedula = txtCedula.getText().trim();

        String sql = "INSERT INTO usuarios (id_usuario, id_rol, nombre, apellidos, correo, telefono, "
                + "usuario, contrasena, estado, cedula_profesional, foto) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);

            ps.setString(1, id);
            ps.setString(2, idRol);
            ps.setString(3, nombre);
            ps.setString(4, apellidos);
            ps.setString(5, correo);
            ps.setString(6, telefono.equals("") ? null : telefono);
            ps.setString(7, usuario);
            ps.setString(8, pass);
            ps.setString(9, estado);
            ps.setString(10, cedula.equals("") ? null : cedula);

            if (archivoImagen != null) {
                FileInputStream fis = new FileInputStream(archivoImagen);
                ps.setBinaryStream(11, fis, (int) archivoImagen.length());
            } else {
                ps.setNull(11, java.sql.Types.LONGVARBINARY);
            }

            ps.executeUpdate();
            ps.close();

            // Si el rol es Paciente, guardamos los datos compartidos en la tabla pacientes
            if (idRol.equals("PAC-04")) {
                String apPaterno = apellidos;
                String apMaterno = null;
                int espacio = apellidos.indexOf(" ");
                if (espacio != -1) {
                    apPaterno = apellidos.substring(0, espacio).trim();
                    apMaterno = apellidos.substring(espacio + 1).trim();
                }

                String sqlPac = "INSERT INTO pacientes (id_paciente, id_usuario, nombre, ap_paterno, ap_materno, "
                        + "fecha_nacimiento, sexo, telefono, correo, foto) "
                        + "VALUES (?, ?, ?, ?, ?, '2000-01-01', 'Femenino', ?, ?, ?)";

                PreparedStatement psPac = cn.prepareStatement(sqlPac);
                psPac.setString(1, id);
                psPac.setString(2, id);
                psPac.setString(3, nombre);
                psPac.setString(4, apPaterno);
                psPac.setString(5, apMaterno);
                psPac.setString(6, telefono.equals("") ? null : telefono);
                psPac.setString(7, correo);

                if (archivoImagen != null) {
                    FileInputStream fisPac = new FileInputStream(archivoImagen);
                    psPac.setBinaryStream(8, fisPac, (int) archivoImagen.length());
                } else {
                    psPac.setNull(8, java.sql.Types.LONGVARBINARY);
                }

                psPac.executeUpdate();
                psPac.close();
            }

            cn.close();

            JOptionPane.showMessageDialog(this, "Usuario guardado correctamente con ID: " + id);
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar (revisa que usuario, correo o cédula no estén repetidos).\n" + e.getMessage());
        }
    }

    // Actualiza los datos del usuario seleccionado
    public void actualizarUsuario() {
        String id = txtIdUsuario.getText().trim();
        if (id.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un usuario de la tabla.");
            return;
        }
        if (!validarCampos()) {
            return;
        }

        String idRol = obtenerIdRol();
        String nombre = txtNombre.getText().trim();
        String apellidos = txtApellidos.getText().trim();
        String correo = txtCorreo.getText().trim();
        String telefono = txtTelefono.getText().trim();
        String usuario = txtUsuario.getText().trim();
        String pass = new String(txtContrasena.getPassword()).trim();
        String estado = cmbEstado.getSelectedItem().toString();
        String cedula = txtCedula.getText().trim();

        String sql;
        if (archivoImagen != null || fotoQuitada) {
            sql = "UPDATE usuarios SET id_rol=?, nombre=?, apellidos=?, correo=?, telefono=?, "
                    + "usuario=?, contrasena=?, estado=?, cedula_profesional=?, foto=? WHERE id_usuario=?";
        } else {
            sql = "UPDATE usuarios SET id_rol=?, nombre=?, apellidos=?, correo=?, telefono=?, "
                    + "usuario=?, contrasena=?, estado=?, cedula_profesional=? WHERE id_usuario=?";
        }

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);

            ps.setString(1, idRol);
            ps.setString(2, nombre);
            ps.setString(3, apellidos);
            ps.setString(4, correo);
            ps.setString(5, telefono.equals("") ? null : telefono);
            ps.setString(6, usuario);
            ps.setString(7, pass);
            ps.setString(8, estado);
            ps.setString(9, cedula.equals("") ? null : cedula);

            if (archivoImagen != null || fotoQuitada) {
                if (archivoImagen != null) {
                    FileInputStream fis = new FileInputStream(archivoImagen);
                    ps.setBinaryStream(10, fis, (int) archivoImagen.length());
                } else {
                    ps.setNull(10, java.sql.Types.LONGVARBINARY);
                }
                ps.setString(11, id);
            } else {
                ps.setString(10, id);
            }

            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Usuario actualizado correctamente.");
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al actualizar: " + e.getMessage());
        }
    }

    // Elimina el usuario seleccionado
    public void eliminarUsuario() {
        String id = txtIdUsuario.getText().trim();
        if (id.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un usuario de la tabla.");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this, "¿Deseas eliminar el usuario " + id + "?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM usuarios WHERE id_usuario = ?";
        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, id);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Usuario eliminado.");
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se puede eliminar porque tiene registros asociados.");
        }
    }

    // Abre la conexión con MySQL
    public Connection conectarBD() throws Exception {
        String url = "jdbc:mysql://localhost:3306/nutrivida?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
        return DriverManager.getConnection(url, "root", "");
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlFondo = new javax.swing.JPanel();
        pnlEncabezado = new javax.swing.JPanel();
        lblTitulo = new javax.swing.JLabel();
        lblSubtitulo = new javax.swing.JLabel();
        btnRegresar = new javax.swing.JButton();
        pnlDatos = new javax.swing.JPanel();
        lblIdUsuario = new javax.swing.JLabel();
        txtIdUsuario = new javax.swing.JTextField();
        lblNombre = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        lblApellidos = new javax.swing.JLabel();
        txtApellidos = new javax.swing.JTextField();
        lblCorreo = new javax.swing.JLabel();
        txtCorreo = new javax.swing.JTextField();
        lblTelefono = new javax.swing.JLabel();
        txtTelefono = new javax.swing.JTextField();
        lblUsuario = new javax.swing.JLabel();
        txtUsuario = new javax.swing.JTextField();
        lblContrasena = new javax.swing.JLabel();
        txtContrasena = new javax.swing.JPasswordField();
        lblRol = new javax.swing.JLabel();
        cmbRol = new javax.swing.JComboBox<>();
        lblEstado = new javax.swing.JLabel();
        cmbEstado = new javax.swing.JComboBox<>();
        lblCedula = new javax.swing.JLabel();
        txtCedula = new javax.swing.JTextField();
        pnlFoto = new javax.swing.JPanel();
        lblFoto = new javax.swing.JLabel();
        btnCargarFoto = new javax.swing.JButton();
        btnQuitarFoto = new javax.swing.JButton();
        btnNuevo = new javax.swing.JButton();
        btnGuardar = new javax.swing.JButton();
        btnActualizar = new javax.swing.JButton();
        btnEliminar = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        lblBuscar = new javax.swing.JLabel();
        txtBuscar = new javax.swing.JTextField();
        btnBuscar = new javax.swing.JButton();
        scrTabla = new javax.swing.JScrollPane();
        tblTabla = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("NutriVida - Usuarios");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(1000, 660));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("Usuarios");
        pnlEncabezado.add(lblTitulo);
        lblTitulo.setBounds(25, 10, 650, 35);

        lblSubtitulo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitulo.setForeground(new java.awt.Color(206, 190, 227));
        lblSubtitulo.setText("Alta y edición de cuentas de acceso y roles del sistema");
        pnlEncabezado.add(lblSubtitulo);
        lblSubtitulo.setBounds(25, 44, 650, 20);

        btnRegresar.setBackground(new java.awt.Color(255, 255, 255));
        btnRegresar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRegresar.setForeground(new java.awt.Color(42, 22, 66));
        btnRegresar.setText("Regresar");
        btnRegresar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnRegresar.setFocusPainted(false);
        btnRegresar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRegresarActionPerformed(evt);
            }
        });
        pnlEncabezado.add(btnRegresar);
        btnRegresar.setBounds(850, 22, 125, 32);

        pnlFondo.add(pnlEncabezado);
        pnlEncabezado.setBounds(0, 0, 1000, 75);

        pnlDatos.setBackground(new java.awt.Color(255, 255, 255));
        pnlDatos.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Datos del usuario", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlDatos.setLayout(null);

        lblIdUsuario.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdUsuario.setForeground(new java.awt.Color(51, 51, 51));
        lblIdUsuario.setText("ID usuario");
        pnlDatos.add(lblIdUsuario);
        lblIdUsuario.setBounds(20, 40, 105, 20);

        txtIdUsuario.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtIdUsuario.setEditable(false);
        txtIdUsuario.setBackground(new java.awt.Color(238, 238, 238));
        txtIdUsuario.setToolTipText("Se genera automáticamente");
        pnlDatos.add(txtIdUsuario);
        txtIdUsuario.setBounds(130, 35, 200, 30);

        lblNombre.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNombre.setForeground(new java.awt.Color(51, 51, 51));
        lblNombre.setText("Nombre(s)");
        pnlDatos.add(lblNombre);
        lblNombre.setBounds(20, 80, 105, 20);

        txtNombre.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtNombre.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtNombreKeyReleased(evt);
            }
        });
        pnlDatos.add(txtNombre);
        txtNombre.setBounds(130, 75, 200, 30);

        lblApellidos.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblApellidos.setForeground(new java.awt.Color(51, 51, 51));
        lblApellidos.setText("Apellidos");
        pnlDatos.add(lblApellidos);
        lblApellidos.setBounds(20, 120, 105, 20);

        txtApellidos.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtApellidos.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtApellidosKeyReleased(evt);
            }
        });
        pnlDatos.add(txtApellidos);
        txtApellidos.setBounds(130, 115, 200, 30);

        lblCorreo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCorreo.setForeground(new java.awt.Color(51, 51, 51));
        lblCorreo.setText("Correo");
        pnlDatos.add(lblCorreo);
        lblCorreo.setBounds(20, 160, 105, 20);

        txtCorreo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCorreo);
        txtCorreo.setBounds(130, 155, 200, 30);

        lblTelefono.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTelefono.setForeground(new java.awt.Color(51, 51, 51));
        lblTelefono.setText("Teléfono");
        pnlDatos.add(lblTelefono);
        lblTelefono.setBounds(20, 200, 105, 20);

        txtTelefono.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtTelefono);
        txtTelefono.setBounds(130, 195, 200, 30);

        lblUsuario.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblUsuario.setForeground(new java.awt.Color(51, 51, 51));
        lblUsuario.setText("Usuario");
        pnlDatos.add(lblUsuario);
        lblUsuario.setBounds(360, 40, 100, 20);

        txtUsuario.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtUsuario);
        txtUsuario.setBounds(465, 35, 210, 30);

        lblContrasena.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblContrasena.setForeground(new java.awt.Color(51, 51, 51));
        lblContrasena.setText("Contraseña");
        pnlDatos.add(lblContrasena);
        lblContrasena.setBounds(360, 80, 100, 20);

        txtContrasena.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtContrasena);
        txtContrasena.setBounds(465, 75, 210, 30);

        lblRol.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblRol.setForeground(new java.awt.Color(51, 51, 51));
        lblRol.setText("Rol");
        pnlDatos.add(lblRol);
        lblRol.setBounds(360, 120, 100, 20);

        cmbRol.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbRol.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Administrador", "Nutriólogo", "Paciente" }));
        cmbRol.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbRolActionPerformed(evt);
            }
        });
        pnlDatos.add(cmbRol);
        cmbRol.setBounds(465, 115, 210, 30);

        lblEstado.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEstado.setForeground(new java.awt.Color(51, 51, 51));
        lblEstado.setText("Estado");
        pnlDatos.add(lblEstado);
        lblEstado.setBounds(360, 160, 100, 20);

        cmbEstado.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbEstado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Activo", "Inactivo" }));
        pnlDatos.add(cmbEstado);
        cmbEstado.setBounds(465, 155, 210, 30);

        lblCedula.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCedula.setForeground(new java.awt.Color(51, 51, 51));
        lblCedula.setText("Cédula prof.");
        pnlDatos.add(lblCedula);
        lblCedula.setBounds(360, 200, 100, 20);

        txtCedula.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtCedula.setToolTipText("Solo para nutriólogos");
        pnlDatos.add(txtCedula);
        txtCedula.setBounds(465, 195, 210, 30);

        pnlFondo.add(pnlDatos);
        pnlDatos.setBounds(20, 90, 700, 280);

        pnlFoto.setBackground(new java.awt.Color(255, 255, 255));
        pnlFoto.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Fotografía", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlFoto.setLayout(null);

        lblFoto.setFont(new java.awt.Font("Segoe UI", 2, 13)); // NOI18N
        lblFoto.setForeground(new java.awt.Color(117, 117, 117));
        lblFoto.setText("Sin foto");
        lblFoto.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblFoto.setBackground(new java.awt.Color(250, 250, 250));
        lblFoto.setOpaque(true);
        lblFoto.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(189, 189, 189), 2));
        pnlFoto.add(lblFoto);
        lblFoto.setBounds(30, 30, 180, 180);

        btnCargarFoto.setBackground(new java.awt.Color(69, 39, 105));
        btnCargarFoto.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnCargarFoto.setForeground(new java.awt.Color(255, 255, 255));
        btnCargarFoto.setText("Cargar");
        btnCargarFoto.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnCargarFoto.setFocusPainted(false);
        btnCargarFoto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCargarFotoActionPerformed(evt);
            }
        });
        pnlFoto.add(btnCargarFoto);
        btnCargarFoto.setBounds(30, 220, 85, 32);

        btnQuitarFoto.setBackground(new java.awt.Color(117, 117, 117));
        btnQuitarFoto.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnQuitarFoto.setForeground(new java.awt.Color(255, 255, 255));
        btnQuitarFoto.setText("Quitar");
        btnQuitarFoto.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnQuitarFoto.setFocusPainted(false);
        btnQuitarFoto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnQuitarFotoActionPerformed(evt);
            }
        });
        pnlFoto.add(btnQuitarFoto);
        btnQuitarFoto.setBounds(125, 220, 85, 32);

        pnlFondo.add(pnlFoto);
        pnlFoto.setBounds(740, 90, 240, 280);

        btnNuevo.setBackground(new java.awt.Color(117, 117, 117));
        btnNuevo.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnNuevo.setForeground(new java.awt.Color(255, 255, 255));
        btnNuevo.setText("Nuevo");
        btnNuevo.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnNuevo.setFocusPainted(false);
        btnNuevo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNuevoActionPerformed(evt);
            }
        });
        pnlFondo.add(btnNuevo);
        btnNuevo.setBounds(20, 385, 110, 36);

        btnGuardar.setBackground(new java.awt.Color(69, 39, 105));
        btnGuardar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnGuardar.setForeground(new java.awt.Color(255, 255, 255));
        btnGuardar.setText("Guardar");
        btnGuardar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnGuardar.setFocusPainted(false);
        btnGuardar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGuardarActionPerformed(evt);
            }
        });
        pnlFondo.add(btnGuardar);
        btnGuardar.setBounds(138, 385, 110, 36);

        btnActualizar.setBackground(new java.awt.Color(25, 118, 210));
        btnActualizar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnActualizar.setForeground(new java.awt.Color(255, 255, 255));
        btnActualizar.setText("Actualizar");
        btnActualizar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnActualizar.setFocusPainted(false);
        btnActualizar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnActualizarActionPerformed(evt);
            }
        });
        pnlFondo.add(btnActualizar);
        btnActualizar.setBounds(256, 385, 110, 36);

        btnEliminar.setBackground(new java.awt.Color(198, 40, 40));
        btnEliminar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnEliminar.setForeground(new java.awt.Color(255, 255, 255));
        btnEliminar.setText("Eliminar");
        btnEliminar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnEliminar.setFocusPainted(false);
        btnEliminar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEliminarActionPerformed(evt);
            }
        });
        pnlFondo.add(btnEliminar);
        btnEliminar.setBounds(374, 385, 110, 36);

        btnLimpiar.setBackground(new java.awt.Color(117, 117, 117));
        btnLimpiar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnLimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnLimpiar.setText("Limpiar");
        btnLimpiar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnLimpiar.setFocusPainted(false);
        btnLimpiar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLimpiarActionPerformed(evt);
            }
        });
        pnlFondo.add(btnLimpiar);
        btnLimpiar.setBounds(492, 385, 110, 36);

        lblBuscar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblBuscar.setForeground(new java.awt.Color(51, 51, 51));
        lblBuscar.setText("Buscar:");
        pnlFondo.add(lblBuscar);
        lblBuscar.setBounds(620, 393, 60, 20);

        txtBuscar.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtBuscar.setToolTipText("Nombre o usuario");
        pnlFondo.add(txtBuscar);
        txtBuscar.setBounds(685, 387, 190, 32);

        btnBuscar.setBackground(new java.awt.Color(42, 22, 66));
        btnBuscar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnBuscar.setForeground(new java.awt.Color(255, 255, 255));
        btnBuscar.setText("Buscar");
        btnBuscar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnBuscar.setFocusPainted(false);
        btnBuscar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBuscarActionPerformed(evt);
            }
        });
        pnlFondo.add(btnBuscar);
        btnBuscar.setBounds(885, 385, 95, 36);

        tblTabla.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblTabla.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Nombre", "Apellidos", "Usuario", "Rol", "Estado"
            }
        ));
        tblTabla.setFillsViewportHeight(true);
        tblTabla.setRowHeight(24);
        tblTabla.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblTablaMouseClicked(evt);
            }
        });
        scrTabla.setViewportView(tblTabla);

        pnlFondo.add(scrTabla);
        scrTabla.setBounds(20, 432, 960, 208);

        getContentPane().add(pnlFondo, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnRegresarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegresarActionPerformed
        this.dispose();
    }//GEN-LAST:event_btnRegresarActionPerformed

    private void btnCargarFotoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCargarFotoActionPerformed
        cargarImagen();
    }//GEN-LAST:event_btnCargarFotoActionPerformed

    private void btnQuitarFotoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnQuitarFotoActionPerformed
        quitarImagen();
    }//GEN-LAST:event_btnQuitarFotoActionPerformed

    private void btnNuevoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNuevoActionPerformed
        nuevoRegistro();
    }//GEN-LAST:event_btnNuevoActionPerformed

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        guardarUsuario();
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizarUsuario();
    }//GEN-LAST:event_btnActualizarActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        eliminarUsuario();
    }//GEN-LAST:event_btnEliminarActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiarCampos();
    }//GEN-LAST:event_btnLimpiarActionPerformed

    private void btnBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBuscarActionPerformed
        cargarTabla(txtBuscar.getText().trim());
    }//GEN-LAST:event_btnBuscarActionPerformed

    private void tblTablaMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblTablaMouseClicked
        seleccionarFila();
    }//GEN-LAST:event_tblTablaMouseClicked

    private void cmbRolActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbRolActionPerformed
        actualizarEstadoCedula();
    }//GEN-LAST:event_cmbRolActionPerformed

    private void txtNombreKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtNombreKeyReleased
        actualizarIdEnVivo();
    }//GEN-LAST:event_txtNombreKeyReleased

    private void txtApellidosKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtApellidosKeyReleased
        actualizarIdEnVivo();
    }//GEN-LAST:event_txtApellidosKeyReleased

    /**
     * Abre un selector de archivos y muestra la imagen escalada en lblFoto.
     */
    private void cargarImagen() {
        javax.swing.JFileChooser selector = new javax.swing.JFileChooser();
        selector.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Imágenes (jpg, png, gif)", "jpg", "jpeg", "png", "gif"));
        if (selector.showOpenDialog(this) == javax.swing.JFileChooser.APPROVE_OPTION) {
            archivoImagen = selector.getSelectedFile();
            java.awt.Image img = new javax.swing.ImageIcon(archivoImagen.getAbsolutePath()).getImage()
                    .getScaledInstance(lblFoto.getWidth(), lblFoto.getHeight(), java.awt.Image.SCALE_SMOOTH);
            lblFoto.setText("");
            lblFoto.setIcon(new javax.swing.ImageIcon(img));
        }
    }

    /**
     * Quita la imagen mostrada.
     */
    private void quitarImagen() {
        archivoImagen = null;
        lblFoto.setIcon(null);
        lblFoto.setText("Sin foto");
    }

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
            java.util.logging.Logger.getLogger(JF_Usuarios.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Usuarios().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnActualizar;
    private javax.swing.JButton btnBuscar;
    private javax.swing.JButton btnCargarFoto;
    private javax.swing.JButton btnEliminar;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JButton btnNuevo;
    private javax.swing.JButton btnQuitarFoto;
    private javax.swing.JButton btnRegresar;
    private javax.swing.JComboBox<String> cmbEstado;
    private javax.swing.JComboBox<String> cmbRol;
    private javax.swing.JLabel lblApellidos;
    private javax.swing.JLabel lblBuscar;
    private javax.swing.JLabel lblCedula;
    private javax.swing.JLabel lblContrasena;
    private javax.swing.JLabel lblCorreo;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JLabel lblFoto;
    private javax.swing.JLabel lblIdUsuario;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblRol;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTelefono;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JLabel lblUsuario;
    private javax.swing.JPanel pnlDatos;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JPanel pnlFoto;
    private javax.swing.JScrollPane scrTabla;
    private javax.swing.JTable tblTabla;
    private javax.swing.JTextField txtApellidos;
    private javax.swing.JTextField txtBuscar;
    private javax.swing.JTextField txtCedula;
    private javax.swing.JPasswordField txtContrasena;
    private javax.swing.JTextField txtCorreo;
    private javax.swing.JTextField txtIdUsuario;
    private javax.swing.JTextField txtNombre;
    private javax.swing.JTextField txtTelefono;
    private javax.swing.JTextField txtUsuario;
    // End of variables declaration//GEN-END:variables
}
