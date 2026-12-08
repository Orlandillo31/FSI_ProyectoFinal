package vistas;

import conexion.Conexion2;
import java.awt.Image;
import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;

/**
 * Registro y expediente de pacientes (consultar, insertar, actualizar y eliminar).
 */
public class JF_Pacientes extends javax.swing.JFrame {

    /** Archivo de imagen seleccionado (para guardarlo en la columna BLOB de la BD). */
    private java.io.File archivoImagen;
    private Conexion2 cnx;
    private boolean fotoQuitada = false;
    private String numeroConsecutivo = "001";
    private String rolUsuario = "";
    private String idPacienteSesion = "";
     
    
    public JF_Pacientes(String rol, String idPaciente) {
        initComponents();
        this.rolUsuario = rol;
        this.idPacienteSesion = idPaciente;

        cnx = new Conexion2();
        if (cnx.conectar("localhost", "nutrivida", "root", "") == 0) {
            JOptionPane.showMessageDialog(this, "Sin conexión a la base de datos");
        }
        cargarTabla("");

        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            configurarModoPaciente();
        } else {
            nuevoRegistro();
        }
    }

    public void configurarModoPaciente() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            lblTitulo.setText("Mi perfil");
            lblSubtitulo.setText("Consulta y actualiza tu información personal");
            btnNuevo.setEnabled(false);
            btnGuardar.setEnabled(false);
            btnEliminar.setEnabled(false);
            btnLimpiar.setEnabled(false);
            txtBuscar.setEnabled(false);
            btnBuscar.setEnabled(false);

            // Selecciona automáticamente su propia fila para llenar el formulario
            if (tblTabla.getRowCount() > 0) {
                tblTabla.setRowSelectionInterval(0, 0);
                seleccionarFila();
            }
        }
    }
    
    // Consulta a la BD qué número consecutivo sigue (ej. "016")
    public void calcularConsecutivo() {
        String maxStr = cnx.obtenerDato("SELECT IFNULL(MAX(CAST(SUBSTRING(id_paciente, 5) AS UNSIGNED)), 0) FROM pacientes");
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

    // Arma el ID en tiempo real con Nombre + Ap. Paterno + Ap. Materno
    public void actualizarIdEnVivo() {
        if (tblTabla.getSelectedRow() != -1) {
            return;
        }

        String nom = txtNombre.getText().trim().toUpperCase();
        String pat = txtApPaterno.getText().trim().toUpperCase();
        String mat = txtApMaterno.getText().trim().toUpperCase();

        char l1 = 'P';
        char l2 = 'A';
        char l3 = 'C';

        if (nom.length() > 0) {
            l1 = nom.charAt(0);
        }
        if (pat.length() > 0) {
            l2 = pat.charAt(0);
        }
        if (mat.length() > 0) {
            l3 = mat.charAt(0);
        }

        txtIdPaciente.setText("" + l1 + l2 + l3 + "-" + numeroConsecutivo);
    }

    // Llena la tabla usando el método entablar de Conexion2
    public void cargarTabla(String buscar) {
        String sql = "SELECT id_paciente AS ID, nombre AS Nombre, "
                + "CONCAT(ap_paterno, ' ', IFNULL(ap_materno, '')) AS Apellidos, "
                + "sexo AS Sexo, fecha_nacimiento AS `Fecha nac.`, "
                + "telefono AS Teléfono, correo AS Correo "
                + "FROM pacientes WHERE 1=1 ";

        if (rolUsuario.equalsIgnoreCase("Paciente") && !idPacienteSesion.equals("")) {
            sql = sql + "AND id_paciente = '" + idPacienteSesion + "' ";
        }

        if (!buscar.equals("")) {
            sql = sql + "AND (nombre LIKE '%" + buscar + "%' "
                    + "OR ap_paterno LIKE '%" + buscar + "%' "
                    + "OR ap_materno LIKE '%" + buscar + "%' "
                    + "OR telefono LIKE '%" + buscar + "%') ";
        }

        sql = sql + "ORDER BY id_paciente";
        cnx.entablar(sql, tblTabla, 11, 16, 20, 10, 12, 13, 18);
    }

    // Al dar clic en una fila, muestra todos los datos del paciente en el formulario
    public void seleccionarFila() {
        int fila = tblTabla.getSelectedRow();
        if (fila == -1) {
            return;
        }

        String id = tblTabla.getValueAt(fila, 0).toString();
        String sql = "SELECT * FROM pacientes WHERE id_paciente = ?";

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                txtIdPaciente.setText(rs.getString("id_paciente"));
                txtNombre.setText(rs.getString("nombre"));
                txtApPaterno.setText(rs.getString("ap_paterno"));
                txtApMaterno.setText(rs.getString("ap_materno"));
                txtFechaNacimiento.setText(rs.getString("fecha_nacimiento"));
                cmbSexo.setSelectedItem(rs.getString("sexo"));
                txtTelefono.setText(rs.getString("telefono"));
                txtCorreo.setText(rs.getString("correo"));
                txtDireccion.setText(rs.getString("direccion"));
                txtOcupacion.setText(rs.getString("ocupacion"));
                txtAlergias.setText(rs.getString("alergias"));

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
            JOptionPane.showMessageDialog(this, "Error al cargar paciente: " + e.getMessage());
        }
    }

    // Prepara el formulario para capturar un paciente nuevo
    public void nuevoRegistro() {
        limpiarCampos();
        calcularConsecutivo();
        actualizarIdEnVivo();
        txtNombre.requestFocus();
    }

    // Limpia todas las cajas de texto, el área de alergias y la foto
    public void limpiarCampos() {
        txtIdPaciente.setText("");
        txtNombre.setText("");
        txtApPaterno.setText("");
        txtApMaterno.setText("");
        txtFechaNacimiento.setText("");
        cmbSexo.setSelectedIndex(0);
        txtTelefono.setText("");
        txtCorreo.setText("");
        txtDireccion.setText("");
        txtOcupacion.setText("");
        txtAlergias.setText("");
        quitarImagen();
        fotoQuitada = false;
        tblTabla.clearSelection();
    }

    // Revisa que los datos obligatorios estén llenos
    public boolean validarCampos() {
        if (txtNombre.getText().trim().equals("")
                || txtApPaterno.getText().trim().equals("")
                || txtFechaNacimiento.getText().trim().equals("")
                || txtTelefono.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Por favor llena Nombre, Apellido paterno, Fecha de nacimiento (aaaa-mm-dd) y Teléfono.");
            return false;
        }
        return true;
    }

    // Inserta un nuevo paciente en la base de datos
    public void guardarPaciente() {
        if (!validarCampos()) {
            return;
        }

        String id = txtIdPaciente.getText().trim();
        String nombre = txtNombre.getText().trim();
        String apPaterno = txtApPaterno.getText().trim();
        String apMaterno = txtApMaterno.getText().trim();
        String fechaNac = txtFechaNacimiento.getText().trim();
        String sexo = cmbSexo.getSelectedItem().toString();
        String telefono = txtTelefono.getText().trim();
        String correo = txtCorreo.getText().trim();
        String direccion = txtDireccion.getText().trim();
        String ocupacion = txtOcupacion.getText().trim();
        String alergias = txtAlergias.getText().trim();

        String sql = "INSERT INTO pacientes (id_paciente, nombre, ap_paterno, ap_materno, fecha_nacimiento, "
                + "sexo, telefono, correo, direccion, ocupacion, alergias, foto) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);

            ps.setString(1, id);
            ps.setString(2, nombre);
            ps.setString(3, apPaterno);
            ps.setString(4, apMaterno.equals("") ? null : apMaterno);
            ps.setString(5, fechaNac);
            ps.setString(6, sexo);
            ps.setString(7, telefono);
            ps.setString(8, correo.equals("") ? null : correo);
            ps.setString(9, direccion.equals("") ? null : direccion);
            ps.setString(10, ocupacion.equals("") ? null : ocupacion);
            ps.setString(11, alergias.equals("") ? null : alergias);

            if (archivoImagen != null) {
                FileInputStream fis = new FileInputStream(archivoImagen);
                ps.setBinaryStream(12, fis, (int) archivoImagen.length());
            } else {
                ps.setNull(12, java.sql.Types.LONGVARBINARY);
            }

            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Paciente registrado correctamente con ID: " + id);
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al guardar paciente (verifica el formato de fecha aaaa-mm-dd):\n" + e.getMessage());
        }
    }

    // Actualiza los datos del paciente seleccionado
    public void actualizarPaciente() {
        String id = txtIdPaciente.getText().trim();
        if (id.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un paciente de la tabla.");
            return;
        }
        if (!validarCampos()) {
            return;
        }

        String nombre = txtNombre.getText().trim();
        String apPaterno = txtApPaterno.getText().trim();
        String apMaterno = txtApMaterno.getText().trim();
        String fechaNac = txtFechaNacimiento.getText().trim();
        String sexo = cmbSexo.getSelectedItem().toString();
        String telefono = txtTelefono.getText().trim();
        String correo = txtCorreo.getText().trim();
        String direccion = txtDireccion.getText().trim();
        String ocupacion = txtOcupacion.getText().trim();
        String alergias = txtAlergias.getText().trim();

        String sql;
        if (archivoImagen != null || fotoQuitada) {
            sql = "UPDATE pacientes SET nombre=?, ap_paterno=?, ap_materno=?, fecha_nacimiento=?, "
                + "sexo=?, telefono=?, correo=?, direccion=?, ocupacion=?, alergias=?, foto=? "
                + "WHERE id_paciente=?";
        } else {
            sql = "UPDATE pacientes SET nombre=?, ap_paterno=?, ap_materno=?, fecha_nacimiento=?, "
                + "sexo=?, telefono=?, correo=?, direccion=?, ocupacion=?, alergias=? "
                + "WHERE id_paciente=?";
        }

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);

            ps.setString(1, nombre);
            ps.setString(2, apPaterno);
            ps.setString(3, apMaterno.equals("") ? null : apMaterno);
            ps.setString(4, fechaNac);
            ps.setString(5, sexo);
            ps.setString(6, telefono);
            ps.setString(7, correo.equals("") ? null : correo);
            ps.setString(8, direccion.equals("") ? null : direccion);
            ps.setString(9, ocupacion.equals("") ? null : ocupacion);
            ps.setString(10, alergias.equals("") ? null : alergias);

            if (archivoImagen != null || fotoQuitada) {
                if (archivoImagen != null) {
                    FileInputStream fis = new FileInputStream(archivoImagen);
                    ps.setBinaryStream(11, fis, (int) archivoImagen.length());
                } else {
                    ps.setNull(11, java.sql.Types.LONGVARBINARY);
                }
                ps.setString(12, id);
            } else {
                ps.setString(11, id);
            }

            ps.executeUpdate();
            ps.close();
            cn.close();

            if (rolUsuario.equalsIgnoreCase("Paciente")) {
            sql = sql + "AND id_paciente = '" + idPacienteSesion + "' ";
        }
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al actualizar paciente: " + e.getMessage());
        }
    }

    // Elimina al paciente seleccionado
    public void eliminarPaciente() {
        String id = txtIdPaciente.getText().trim();
        if (id.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un paciente de la tabla.");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this, "¿Seguro que deseas eliminar al paciente " + id + "?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM pacientes WHERE id_paciente = ?";
        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, id);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Paciente eliminado correctamente.");
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se puede eliminar este paciente porque ya tiene citas o consultas registradas.");
        }
    }

    // Abre la conexión directa con MySQL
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
        lblIdPaciente = new javax.swing.JLabel();
        txtIdPaciente = new javax.swing.JTextField();
        lblNombre = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        lblApPaterno = new javax.swing.JLabel();
        txtApPaterno = new javax.swing.JTextField();
        lblApMaterno = new javax.swing.JLabel();
        txtApMaterno = new javax.swing.JTextField();
        lblFechaNacimiento = new javax.swing.JLabel();
        txtFechaNacimiento = new javax.swing.JTextField();
        lblSexo = new javax.swing.JLabel();
        cmbSexo = new javax.swing.JComboBox<>();
        lblTelefono = new javax.swing.JLabel();
        txtTelefono = new javax.swing.JTextField();
        lblCorreo = new javax.swing.JLabel();
        txtCorreo = new javax.swing.JTextField();
        lblDireccion = new javax.swing.JLabel();
        txtDireccion = new javax.swing.JTextField();
        lblOcupacion = new javax.swing.JLabel();
        txtOcupacion = new javax.swing.JTextField();
        lblAlergias = new javax.swing.JLabel();
        scrAlergias = new javax.swing.JScrollPane();
        txtAlergias = new javax.swing.JTextArea();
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
        setTitle("NutriVida - Pacientes");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(1000, 660));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("Pacientes");
        pnlEncabezado.add(lblTitulo);
        lblTitulo.setBounds(25, 10, 650, 35);

        lblSubtitulo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitulo.setForeground(new java.awt.Color(206, 190, 227));
        lblSubtitulo.setText("Registro de pacientes y datos de su expediente");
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
        pnlDatos.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Datos del paciente", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlDatos.setLayout(null);

        lblIdPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdPaciente.setForeground(new java.awt.Color(51, 51, 51));
        lblIdPaciente.setText("ID paciente");
        pnlDatos.add(lblIdPaciente);
        lblIdPaciente.setBounds(20, 35, 105, 20);

        txtIdPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtIdPaciente.setEditable(false);
        txtIdPaciente.setBackground(new java.awt.Color(238, 238, 238));
        txtIdPaciente.setToolTipText("Se genera automáticamente");
        pnlDatos.add(txtIdPaciente);
        txtIdPaciente.setBounds(130, 30, 200, 30);

        lblNombre.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNombre.setForeground(new java.awt.Color(51, 51, 51));
        lblNombre.setText("Nombre(s)");
        pnlDatos.add(lblNombre);
        lblNombre.setBounds(20, 73, 105, 20);

        txtNombre.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtNombre.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtNombreKeyReleased(evt);
            }
        });
        pnlDatos.add(txtNombre);
        txtNombre.setBounds(130, 68, 200, 30);

        lblApPaterno.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblApPaterno.setForeground(new java.awt.Color(51, 51, 51));
        lblApPaterno.setText("Ap. paterno");
        pnlDatos.add(lblApPaterno);
        lblApPaterno.setBounds(20, 111, 105, 20);

        txtApPaterno.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtApPaterno.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtApPaternoKeyReleased(evt);
            }
        });
        pnlDatos.add(txtApPaterno);
        txtApPaterno.setBounds(130, 106, 200, 30);

        lblApMaterno.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblApMaterno.setForeground(new java.awt.Color(51, 51, 51));
        lblApMaterno.setText("Ap. materno");
        pnlDatos.add(lblApMaterno);
        lblApMaterno.setBounds(20, 149, 105, 20);

        txtApMaterno.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtApMaterno.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtApMaternoKeyReleased(evt);
            }
        });
        pnlDatos.add(txtApMaterno);
        txtApMaterno.setBounds(130, 144, 200, 30);

        lblFechaNacimiento.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFechaNacimiento.setForeground(new java.awt.Color(51, 51, 51));
        lblFechaNacimiento.setText("Fecha nac.");
        pnlDatos.add(lblFechaNacimiento);
        lblFechaNacimiento.setBounds(20, 187, 105, 20);

        txtFechaNacimiento.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFechaNacimiento.setToolTipText("Formato aaaa-mm-dd");
        pnlDatos.add(txtFechaNacimiento);
        txtFechaNacimiento.setBounds(130, 182, 200, 30);

        lblSexo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSexo.setForeground(new java.awt.Color(51, 51, 51));
        lblSexo.setText("Sexo");
        pnlDatos.add(lblSexo);
        lblSexo.setBounds(360, 35, 100, 20);

        cmbSexo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbSexo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Femenino", "Masculino" }));
        pnlDatos.add(cmbSexo);
        cmbSexo.setBounds(465, 30, 210, 30);

        lblTelefono.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTelefono.setForeground(new java.awt.Color(51, 51, 51));
        lblTelefono.setText("Teléfono");
        pnlDatos.add(lblTelefono);
        lblTelefono.setBounds(360, 73, 100, 20);

        txtTelefono.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtTelefono);
        txtTelefono.setBounds(465, 68, 210, 30);

        lblCorreo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCorreo.setForeground(new java.awt.Color(51, 51, 51));
        lblCorreo.setText("Correo");
        pnlDatos.add(lblCorreo);
        lblCorreo.setBounds(360, 111, 100, 20);

        txtCorreo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCorreo);
        txtCorreo.setBounds(465, 106, 210, 30);

        lblDireccion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDireccion.setForeground(new java.awt.Color(51, 51, 51));
        lblDireccion.setText("Dirección");
        pnlDatos.add(lblDireccion);
        lblDireccion.setBounds(360, 149, 100, 20);

        txtDireccion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtDireccion);
        txtDireccion.setBounds(465, 144, 210, 30);

        lblOcupacion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblOcupacion.setForeground(new java.awt.Color(51, 51, 51));
        lblOcupacion.setText("Ocupación");
        pnlDatos.add(lblOcupacion);
        lblOcupacion.setBounds(360, 187, 100, 20);

        txtOcupacion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtOcupacion);
        txtOcupacion.setBounds(465, 182, 210, 30);

        lblAlergias.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblAlergias.setForeground(new java.awt.Color(51, 51, 51));
        lblAlergias.setText("Alergias / padec.");
        pnlDatos.add(lblAlergias);
        lblAlergias.setBounds(20, 228, 110, 20);

        txtAlergias.setColumns(20);
        txtAlergias.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtAlergias.setLineWrap(true);
        txtAlergias.setRows(2);
        txtAlergias.setWrapStyleWord(true);
        scrAlergias.setViewportView(txtAlergias);

        pnlDatos.add(scrAlergias);
        scrAlergias.setBounds(130, 222, 545, 46);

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
        txtBuscar.setToolTipText("Nombre o teléfono");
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
                "ID", "Nombre", "Apellidos", "Sexo", "Fecha nac.", "Teléfono", "Correo"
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
        guardarPaciente();
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizarPaciente();
        limpiarCampos();
        JOptionPane.showMessageDialog(this, "Se actualizaron los datos correctamente");
    }//GEN-LAST:event_btnActualizarActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        eliminarPaciente();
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

    private void txtNombreKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtNombreKeyReleased
        actualizarIdEnVivo();
    }//GEN-LAST:event_txtNombreKeyReleased

    private void txtApPaternoKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtApPaternoKeyReleased
        actualizarIdEnVivo();
    }//GEN-LAST:event_txtApPaternoKeyReleased

    private void txtApMaternoKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtApMaternoKeyReleased
        actualizarIdEnVivo();
    }//GEN-LAST:event_txtApMaternoKeyReleased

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
            java.util.logging.Logger.getLogger(JF_Pacientes.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Pacientes("", "").setVisible(true);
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
    private javax.swing.JComboBox<String> cmbSexo;
    private javax.swing.JLabel lblAlergias;
    private javax.swing.JLabel lblApMaterno;
    private javax.swing.JLabel lblApPaterno;
    private javax.swing.JLabel lblBuscar;
    private javax.swing.JLabel lblCorreo;
    private javax.swing.JLabel lblDireccion;
    private javax.swing.JLabel lblFechaNacimiento;
    private javax.swing.JLabel lblFoto;
    private javax.swing.JLabel lblIdPaciente;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblOcupacion;
    private javax.swing.JLabel lblSexo;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTelefono;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JPanel pnlDatos;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JPanel pnlFoto;
    private javax.swing.JScrollPane scrAlergias;
    private javax.swing.JScrollPane scrTabla;
    private javax.swing.JTable tblTabla;
    private javax.swing.JTextArea txtAlergias;
    private javax.swing.JTextField txtApMaterno;
    private javax.swing.JTextField txtApPaterno;
    private javax.swing.JTextField txtBuscar;
    private javax.swing.JTextField txtCorreo;
    private javax.swing.JTextField txtDireccion;
    private javax.swing.JTextField txtFechaNacimiento;
    private javax.swing.JTextField txtIdPaciente;
    private javax.swing.JTextField txtNombre;
    private javax.swing.JTextField txtOcupacion;
    private javax.swing.JTextField txtTelefono;
    // End of variables declaration//GEN-END:variables
}
