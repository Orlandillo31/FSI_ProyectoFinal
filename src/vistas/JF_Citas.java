package vistas;

import conexion.Conexion2;
import conexion.Conexion2.ItemCombo;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * Agenda de citas entre pacientes y nutriólogos (consultar, insertar,
 * actualizar y cancelar).
 */
public class JF_Citas extends javax.swing.JFrame {

    private Conexion2 cnx;
    private String rolUsuario = "";
    private String idSesion = "";

    public JF_Citas(String rol, String idUsuario) {
        initComponents();
        this.rolUsuario = rol;
        this.idSesion = idUsuario;

        cnx = new Conexion2();
        if (cnx.conectar("localhost", "nutrivida", "root", "") == 0) {
            JOptionPane.showMessageDialog(this, "Sin conexión a la base de datos");
        }

        cargarCombos();
        cargarTabla("", "", "Todas", "");

        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            configurarModoPaciente();
        } else {
            nuevoRegistro();
            // Si entró un nutriólogo, lo preseleccionamos en el combo
            if (rolUsuario.equalsIgnoreCase("Nutriólogo") || rolUsuario.equalsIgnoreCase("Nutriologo")) {
                seleccionarEnCombo(cmbNutriologo, idSesion);
            }
        }
    }

    public void configurarModoPaciente() {
        lblTitulo.setText("Mis citas");
        lblSubtitulo.setText("Consulta tus citas programadas y tu historial");
        btnNuevo.setEnabled(false);
        btnGuardar.setEnabled(false);
        btnActualizar.setEnabled(false);
        btnEliminar.setEnabled(false);
        btnLimpiar.setEnabled(false);
        cmbPaciente.setEnabled(false);
        cmbNutriologo.setEnabled(false);
        txtFecha.setEnabled(false);
        cmbHora.setEnabled(false);
        cmbTipo.setEnabled(false);
        cmbEstado.setEnabled(false);
        txtCosto.setEnabled(false);
        txtMotivo.setEnabled(false);
        txtBuscar.setEnabled(false);
        btnBuscar.setEnabled(false);
        seleccionarEnCombo(cmbPaciente, idSesion);
    }

    public Connection conectarBD() throws Exception {
        String url = "jdbc:mysql://localhost:3306/nutrivida?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
        return DriverManager.getConnection(url, "root", "");
    }

    // Llena los combos usando ItemCombo
    public void cargarCombos() {
        try {
            Connection cn = conectarBD();

            // Cargar pacientes como ItemCombo sin tocar el Design
            javax.swing.DefaultComboBoxModel modeloPac = new javax.swing.DefaultComboBoxModel();
            PreparedStatement psPac = cn.prepareStatement(
                    "SELECT id_paciente, CONCAT(nombre, ' ', ap_paterno, ' ', IFNULL(ap_materno, '')) AS nom FROM pacientes ORDER BY nombre");
            ResultSet rsPac = psPac.executeQuery();
            while (rsPac.next()) {
                modeloPac.addElement(new ItemCombo(rsPac.getString("id_paciente"), rsPac.getString("nom").trim()));
            }
            cmbPaciente.setModel(modeloPac);
            rsPac.close();
            psPac.close();

            // Cargar nutriólogos activos (rol NUT-02) como ItemCombo
            javax.swing.DefaultComboBoxModel modeloNut = new javax.swing.DefaultComboBoxModel();
            PreparedStatement psNut = cn.prepareStatement(
                    "SELECT id_usuario, CONCAT(nombre, ' ', apellidos) AS nom FROM usuarios WHERE id_rol = 'NUT-02' AND estado = 'Activo' ORDER BY nombre");
            ResultSet rsNut = psNut.executeQuery();
            while (rsNut.next()) {
                modeloNut.addElement(new ItemCombo(rsNut.getString("id_usuario"), rsNut.getString("nom").trim()));
            }
            cmbNutriologo.setModel(modeloNut);
            rsNut.close();
            psNut.close();

            cn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar listas: " + e.getMessage());
        }
    }

    public void seleccionarEnCombo(javax.swing.JComboBox combo, String idBuscado) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            Object obj = combo.getItemAt(i);
            if (obj instanceof ItemCombo) {
                ItemCombo item = (ItemCombo) obj;
                if (item.getId().equals(idBuscado)) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
        }
    }

    // Genera el siguiente ID automático (ej. CIT-062)
    public void generarSiguienteId() {
        String maxStr = cnx.obtenerDato("SELECT IFNULL(MAX(CAST(SUBSTRING(id_cita, 5) AS UNSIGNED)), 0) FROM citas");
        int num = 1;
        if (!maxStr.equals("")) {
            num = Integer.parseInt(maxStr) + 1;
        }
        String texto = "" + num;
        while (texto.length() < 3) {
            texto = "0" + texto;
        }
        txtIdCita.setText("CIT-" + texto);
    }

    // Llena la tabla usando la vista agenda_citas
    public void cargarTabla(String desde, String hasta, String estado, String buscar) {
        String sql = "SELECT id_cita AS ID, "
                + "paciente AS Paciente, "
                + "nutriologo AS Nutriólogo, "
                + "fecha AS Fecha, "
                + "TIME_FORMAT(hora, '%H:%i') AS Hora, "
                + "tipo AS Tipo, "
                + "estado AS Estado "
                + "FROM agenda_citas "
                + "WHERE 1=1 ";

        // Filtro de seguridad obligatorio si entró un Paciente: solo sus citas
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            sql = sql + "AND id_cita IN (SELECT id_cita FROM citas WHERE id_paciente = '" + idSesion + "') ";
        }

        if (!desde.equals("")) {
            sql = sql + "AND fecha >= '" + desde + "' ";
        }
        if (!hasta.equals("")) {
            sql = sql + "AND fecha <= '" + hasta + "' ";
        }
        if (!estado.equals("Todas") && !estado.equals("")) {
            sql = sql + "AND estado = '" + estado + "' ";
        }
        if (!buscar.equals("")) {
            sql = sql + "AND (paciente LIKE '%" + buscar + "%' "
                    + "OR nutriologo LIKE '%" + buscar + "%' "
                    + "OR id_cita LIKE '%" + buscar + "%') ";
        }

        sql = sql + "ORDER BY fecha DESC, hora ASC";
        cnx.entablar(sql, tblTabla, 10, 22, 22, 12, 9, 13, 12);
        lblTotalCitas.setText("Citas encontradas: " + tblTabla.getRowCount());
    }

    // Usa el procedimiento almacenado citas_por_nutriologo(pid_nutriologo, pfecha)
    public void cargarAgendaNutriologoHoy(String idNutriologo, String nombreNutriologo, String fecha) {
        DefaultTableModel modelo = new DefaultTableModel(
                new Object[]{"ID", "Paciente", "Nutriólogo", "Fecha", "Hora", "Tipo", "Estado"}, 0);

        try {
            Connection cn = conectarBD();
            CallableStatement cs = cn.prepareCall("{CALL citas_por_nutriologo(?, ?)}");
            cs.setString(1, idNutriologo);
            cs.setString(2, fecha);
            ResultSet rs = cs.executeQuery();

            while (rs.next()) {
                String hora = rs.getString("hora");
                if (hora != null && hora.length() >= 5) {
                    hora = hora.substring(0, 5);
                }
                modelo.addRow(new Object[]{
                    rs.getString("id_cita"),
                    rs.getString("paciente"),
                    nombreNutriologo,
                    fecha,
                    hora,
                    rs.getString("tipo"),
                    rs.getString("estado")
                });
            }

            rs.close();
            cs.close();
            cn.close();

            tblTabla.setModel(modelo);
            lblTotalCitas.setText("Citas del nutriólogo hoy: " + tblTabla.getRowCount());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al consultar agenda del nutriólogo: " + e.getMessage());
        }
    }

    public void seleccionarFila() {
        int fila = tblTabla.getSelectedRow();
        if (fila == -1) {
            return;
        }

        String idCita = tblTabla.getValueAt(fila, 0).toString();
        try {
            Connection cn = conectarBD();
            String sql = "SELECT * FROM citas WHERE id_cita = ?";
            if (rolUsuario.equalsIgnoreCase("Paciente")) {
                sql = "SELECT * FROM citas WHERE id_cita = ? AND id_paciente = ?";
            }

            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, idCita);
            if (rolUsuario.equalsIgnoreCase("Paciente")) {
                ps.setString(2, idSesion);
            }

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                txtIdCita.setText(rs.getString("id_cita"));
                seleccionarEnCombo(cmbPaciente, rs.getString("id_paciente"));
                seleccionarEnCombo(cmbNutriologo, rs.getString("id_nutriologo"));
                txtFecha.setText(rs.getString("fecha"));

                String hora = rs.getString("hora");
                if (hora != null && hora.length() >= 5) {
                    cmbHora.setSelectedItem(hora.substring(0, 5));
                }

                cmbTipo.setSelectedItem(rs.getString("tipo"));
                cmbEstado.setSelectedItem(rs.getString("estado"));
                txtCosto.setText(rs.getString("costo"));
                txtMotivo.setText(rs.getString("motivo"));
            }
            rs.close();
            ps.close();
            cn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar cita: " + e.getMessage());
        }
    }

    public void nuevoRegistro() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            return;
        }
        limpiarCampos();
        generarSiguienteId();
        txtFecha.setText(LocalDate.now().toString());
        txtCosto.setText("350");
        txtFecha.requestFocus();
    }

    public void limpiarCampos() {
        txtIdCita.setText("");
        if (cmbPaciente.getItemCount() > 0) {
            cmbPaciente.setSelectedIndex(0);
        }
        if (cmbNutriologo.getItemCount() > 0) {
            cmbNutriologo.setSelectedIndex(0);
        }
        txtFecha.setText("");
        cmbHora.setSelectedIndex(0);
        cmbTipo.setSelectedIndex(0);
        cmbEstado.setSelectedIndex(0);
        txtCosto.setText("");
        txtMotivo.setText("");
        tblTabla.clearSelection();
    }

    public boolean validarCampos() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para crear o modificar citas.");
            return false;
        }
        if (txtFecha.getText().trim().equals("") || txtCosto.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Por favor captura la fecha (aaaa-mm-dd) y el costo.");
            return false;
        }
        if (cmbPaciente.getSelectedItem() == null || cmbNutriologo.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this, "Selecciona un paciente y un nutriólogo.");
            return false;
        }
        return true;
    }

    // Inserta usando el procedimiento almacenado agendar_cita
    public void guardarCita() {
        if (!validarCampos()) {
            return;
        }

        String idCita = txtIdCita.getText().trim();
        ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
        ItemCombo nut = (ItemCombo) cmbNutriologo.getSelectedItem();
        String fecha = txtFecha.getText().trim();
        String hora = cmbHora.getSelectedItem().toString() + ":00";
        String tipo = cmbTipo.getSelectedItem().toString();
        float costo = Float.parseFloat(txtCosto.getText().trim());
        String motivo = txtMotivo.getText().trim();

        try {
            Connection cn = conectarBD();
            // 10 signos de interrogación (8 IN + 2 OUT)
            CallableStatement cs = cn.prepareCall("{CALL agendar_cita(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}");
            cs.setString(1, idCita);
            cs.setString(2, pac.getId());
            cs.setString(3, nut.getId());
            cs.setString(4, fecha);
            cs.setString(5, hora);
            cs.setString(6, tipo);
            cs.setFloat(7, costo);
            cs.setString(8, motivo);

            // Registrar los parámetros de salida
            cs.registerOutParameter(9, java.sql.Types.INTEGER);
            cs.registerOutParameter(10, java.sql.Types.VARCHAR);

            cs.execute();

            int estado = cs.getInt(9);
            String mensaje = cs.getString(10);

            cs.close();
            cn.close();

            JOptionPane.showMessageDialog(this, mensaje);
            if (estado == 1) {
                cargarTabla("", "", "Todas", "");
                nuevoRegistro();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error de conexión o ejecución:\n" + e.getMessage());
        }
    }

    public void actualizarCita() {
        if (!validarCampos()) {
            return;
        }
        String idCita = txtIdCita.getText().trim();
        if (idCita.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero una cita de la tabla.");
            return;
        }

        ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
        ItemCombo nut = (ItemCombo) cmbNutriologo.getSelectedItem();
        String fecha = txtFecha.getText().trim();
        String hora = cmbHora.getSelectedItem().toString() + ":00";
        String tipo = cmbTipo.getSelectedItem().toString();
        String estado = cmbEstado.getSelectedItem().toString();
        float costo = Float.parseFloat(txtCosto.getText().trim());
        String motivo = txtMotivo.getText().trim();

        String sql = "UPDATE citas SET id_paciente=?, id_nutriologo=?, fecha=?, hora=?, "
                + "tipo=?, estado=?, costo=?, motivo=? WHERE id_cita=?";
        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, pac.getId());
            ps.setString(2, nut.getId());
            ps.setString(3, fecha);
            ps.setString(4, hora);
            ps.setString(5, tipo);
            ps.setString(6, estado);
            ps.setFloat(7, costo);
            ps.setString(8, motivo);
            ps.setString(9, idCita);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Cita actualizada correctamente.");
            cargarTabla("", "", "Todas", "");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al actualizar cita: " + e.getMessage());
        }
    }

    // Cancela la cita usando el procedimiento almacenado cancelar_cita
    public void cancelarCita() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para cancelar citas desde esta ventana.");
            return;
        }

        String idCita = txtIdCita.getText().trim();
        if (idCita.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero una cita de la tabla.");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this, "¿Deseas cancelar la cita " + idCita + "?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Connection cn = conectarBD();
            CallableStatement cs = cn.prepareCall("{CALL cancelar_cita(?, ?, ?)}");
            cs.setString(1, idCita);
            cs.registerOutParameter(2, java.sql.Types.INTEGER);
            cs.registerOutParameter(3, java.sql.Types.VARCHAR);
            cs.execute();

            int estado = cs.getInt(2);
            String mensaje = cs.getString(3);
            cs.close();
            cn.close();

            JOptionPane.showMessageDialog(this, mensaje);
            if (estado == 1) {
                cargarTabla("", "", "Todas", "");
                nuevoRegistro();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cancelar cita: " + e.getMessage());
        }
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
        lblIdCita = new javax.swing.JLabel();
        txtIdCita = new javax.swing.JTextField();
        lblPaciente = new javax.swing.JLabel();
        cmbPaciente = new javax.swing.JComboBox<>();
        lblNutriologo = new javax.swing.JLabel();
        cmbNutriologo = new javax.swing.JComboBox<>();
        lblFecha = new javax.swing.JLabel();
        txtFecha = new javax.swing.JTextField();
        lblHora = new javax.swing.JLabel();
        cmbHora = new javax.swing.JComboBox<>();
        lblTipo = new javax.swing.JLabel();
        cmbTipo = new javax.swing.JComboBox<>();
        lblEstado = new javax.swing.JLabel();
        cmbEstado = new javax.swing.JComboBox<>();
        lblCosto = new javax.swing.JLabel();
        txtCosto = new javax.swing.JTextField();
        lblMotivo = new javax.swing.JLabel();
        scrMotivo = new javax.swing.JScrollPane();
        txtMotivo = new javax.swing.JTextArea();
        pnlFiltros = new javax.swing.JPanel();
        lblDesde = new javax.swing.JLabel();
        txtFiltroDesde = new javax.swing.JTextField();
        lblHasta = new javax.swing.JLabel();
        txtFiltroHasta = new javax.swing.JTextField();
        lblFiltroEstado = new javax.swing.JLabel();
        cmbFiltroEstado = new javax.swing.JComboBox<>();
        btnFiltrar = new javax.swing.JButton();
        btnCitasHoy = new javax.swing.JButton();
        lblTotalCitas = new javax.swing.JLabel();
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
        setTitle("NutriVida - Citas");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(1000, 660));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("Citas");
        pnlEncabezado.add(lblTitulo);
        lblTitulo.setBounds(25, 10, 650, 35);

        lblSubtitulo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitulo.setForeground(new java.awt.Color(206, 190, 227));
        lblSubtitulo.setText("Agenda de citas: programar, reprogramar y dar seguimiento");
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
        pnlDatos.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Datos de la cita", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlDatos.setLayout(null);

        lblIdCita.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdCita.setForeground(new java.awt.Color(51, 51, 51));
        lblIdCita.setText("ID cita");
        pnlDatos.add(lblIdCita);
        lblIdCita.setBounds(20, 37, 95, 20);

        txtIdCita.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtIdCita.setEditable(false);
        txtIdCita.setBackground(new java.awt.Color(238, 238, 238));
        txtIdCita.setToolTipText("Se genera automáticamente");
        pnlDatos.add(txtIdCita);
        txtIdCita.setBounds(120, 32, 180, 30);

        lblPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPaciente.setForeground(new java.awt.Color(51, 51, 51));
        lblPaciente.setText("Paciente");
        pnlDatos.add(lblPaciente);
        lblPaciente.setBounds(20, 77, 95, 20);

        cmbPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbPaciente.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccionar paciente" }));
        pnlDatos.add(cmbPaciente);
        cmbPaciente.setBounds(120, 72, 180, 30);

        lblNutriologo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNutriologo.setForeground(new java.awt.Color(51, 51, 51));
        lblNutriologo.setText("Nutriólogo");
        pnlDatos.add(lblNutriologo);
        lblNutriologo.setBounds(20, 117, 95, 20);

        cmbNutriologo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbNutriologo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccionar nutriólogo" }));
        pnlDatos.add(cmbNutriologo);
        cmbNutriologo.setBounds(120, 112, 180, 30);

        lblFecha.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFecha.setForeground(new java.awt.Color(51, 51, 51));
        lblFecha.setText("Fecha");
        pnlDatos.add(lblFecha);
        lblFecha.setBounds(20, 157, 95, 20);

        txtFecha.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFecha.setToolTipText("Formato aaaa-mm-dd");
        pnlDatos.add(txtFecha);
        txtFecha.setBounds(120, 152, 180, 30);

        lblHora.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHora.setForeground(new java.awt.Color(51, 51, 51));
        lblHora.setText("Hora");
        pnlDatos.add(lblHora);
        lblHora.setBounds(320, 37, 70, 20);

        cmbHora.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbHora.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "11:00", "11:30", "12:00", "12:30", "13:00", "13:30", "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", "17:00", "17:30", "18:00" }));
        pnlDatos.add(cmbHora);
        cmbHora.setBounds(395, 32, 200, 30);

        lblTipo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTipo.setForeground(new java.awt.Color(51, 51, 51));
        lblTipo.setText("Tipo");
        pnlDatos.add(lblTipo);
        lblTipo.setBounds(320, 77, 70, 20);

        cmbTipo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbTipo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Primera vez", "Seguimiento", "Control mensual" }));
        pnlDatos.add(cmbTipo);
        cmbTipo.setBounds(395, 72, 200, 30);

        lblEstado.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEstado.setForeground(new java.awt.Color(51, 51, 51));
        lblEstado.setText("Estado");
        pnlDatos.add(lblEstado);
        lblEstado.setBounds(320, 117, 70, 20);

        cmbEstado.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbEstado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Programada", "Confirmada", "Completada", "Cancelada", "No asistió" }));
        pnlDatos.add(cmbEstado);
        cmbEstado.setBounds(395, 112, 200, 30);

        lblCosto.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCosto.setForeground(new java.awt.Color(51, 51, 51));
        lblCosto.setText("Costo ($)");
        pnlDatos.add(lblCosto);
        lblCosto.setBounds(320, 157, 70, 20);

        txtCosto.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCosto);
        txtCosto.setBounds(395, 152, 200, 30);

        lblMotivo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblMotivo.setForeground(new java.awt.Color(51, 51, 51));
        lblMotivo.setText("Motivo / notas");
        pnlDatos.add(lblMotivo);
        lblMotivo.setBounds(20, 200, 95, 20);

        txtMotivo.setColumns(20);
        txtMotivo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtMotivo.setLineWrap(true);
        txtMotivo.setRows(3);
        txtMotivo.setWrapStyleWord(true);
        scrMotivo.setViewportView(txtMotivo);

        pnlDatos.add(scrMotivo);
        scrMotivo.setBounds(120, 195, 475, 70);

        pnlFondo.add(pnlDatos);
        pnlDatos.setBounds(20, 90, 620, 280);

        pnlFiltros.setBackground(new java.awt.Color(255, 255, 255));
        pnlFiltros.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Filtrar agenda", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlFiltros.setLayout(null);

        lblDesde.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDesde.setForeground(new java.awt.Color(51, 51, 51));
        lblDesde.setText("Desde");
        pnlFiltros.add(lblDesde);
        lblDesde.setBounds(20, 37, 70, 20);

        txtFiltroDesde.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFiltroDesde.setToolTipText("aaaa-mm-dd");
        pnlFiltros.add(txtFiltroDesde);
        txtFiltroDesde.setBounds(95, 32, 200, 30);

        lblHasta.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHasta.setForeground(new java.awt.Color(51, 51, 51));
        lblHasta.setText("Hasta");
        pnlFiltros.add(lblHasta);
        lblHasta.setBounds(20, 77, 70, 20);

        txtFiltroHasta.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFiltroHasta.setToolTipText("aaaa-mm-dd");
        pnlFiltros.add(txtFiltroHasta);
        txtFiltroHasta.setBounds(95, 72, 200, 30);

        lblFiltroEstado.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFiltroEstado.setForeground(new java.awt.Color(51, 51, 51));
        lblFiltroEstado.setText("Estado");
        pnlFiltros.add(lblFiltroEstado);
        lblFiltroEstado.setBounds(20, 117, 70, 20);

        cmbFiltroEstado.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbFiltroEstado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todas", "Programada", "Confirmada", "Completada", "Cancelada", "No asistió" }));
        pnlFiltros.add(cmbFiltroEstado);
        cmbFiltroEstado.setBounds(95, 112, 200, 30);

        btnFiltrar.setBackground(new java.awt.Color(42, 22, 66));
        btnFiltrar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnFiltrar.setForeground(new java.awt.Color(255, 255, 255));
        btnFiltrar.setText("Filtrar");
        btnFiltrar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnFiltrar.setFocusPainted(false);
        btnFiltrar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFiltrarActionPerformed(evt);
            }
        });
        pnlFiltros.add(btnFiltrar);
        btnFiltrar.setBounds(20, 160, 135, 36);

        btnCitasHoy.setBackground(new java.awt.Color(104, 159, 56));
        btnCitasHoy.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCitasHoy.setForeground(new java.awt.Color(255, 255, 255));
        btnCitasHoy.setText("Citas de hoy");
        btnCitasHoy.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnCitasHoy.setFocusPainted(false);
        btnCitasHoy.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCitasHoyActionPerformed(evt);
            }
        });
        pnlFiltros.add(btnCitasHoy);
        btnCitasHoy.setBounds(160, 160, 135, 36);

        lblTotalCitas.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTotalCitas.setForeground(new java.awt.Color(42, 22, 66));
        lblTotalCitas.setText("Citas encontradas: 0");
        pnlFiltros.add(lblTotalCitas);
        lblTotalCitas.setBounds(20, 220, 275, 25);

        pnlFondo.add(pnlFiltros);
        pnlFiltros.setBounds(660, 90, 320, 280);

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
        txtBuscar.setToolTipText("Nombre del paciente");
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
                "ID", "Paciente", "Nutriólogo", "Fecha", "Hora", "Tipo", "Estado"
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

    private void btnNuevoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNuevoActionPerformed
        nuevoRegistro();
    }//GEN-LAST:event_btnNuevoActionPerformed

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        guardarCita();
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizarCita();
    }//GEN-LAST:event_btnActualizarActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        cancelarCita();
    }//GEN-LAST:event_btnEliminarActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiarCampos();
    }//GEN-LAST:event_btnLimpiarActionPerformed

    private void btnBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBuscarActionPerformed
        cargarTabla("", "", "Todas", txtBuscar.getText().trim());
    }//GEN-LAST:event_btnBuscarActionPerformed

    private void btnFiltrarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFiltrarActionPerformed
        cargarTabla(txtFiltroDesde.getText().trim(), txtFiltroHasta.getText().trim(), cmbFiltroEstado.getSelectedItem().toString(), "");
    }//GEN-LAST:event_btnFiltrarActionPerformed

    private void btnCitasHoyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCitasHoyActionPerformed
        String hoy = LocalDate.now().toString();
        txtFiltroDesde.setText(hoy);
        txtFiltroHasta.setText(hoy);

        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            cargarTabla(hoy, hoy, "Todas", "");
        } else {
            // Saca el ID y nombre del nutriólogo seleccionado (sirve tanto con ItemCombo como con texto)
            Object sel = cmbNutriologo.getSelectedItem();
            if (sel != null) {
                String idNut = (sel instanceof ItemCombo) ? ((ItemCombo) sel).getId() : sel.toString().split(" - ")[0];
                String nomNut = (sel instanceof ItemCombo) ? sel.toString() : sel.toString().split(" - ")[1];
                cargarAgendaNutriologoHoy(idNut, nomNut, hoy);
            } else {
                cargarTabla(hoy, hoy, "Todas", "");
            }
        }
    }//GEN-LAST:event_btnCitasHoyActionPerformed

    private void tblTablaMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblTablaMouseClicked
        seleccionarFila();
    }//GEN-LAST:event_tblTablaMouseClicked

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
            java.util.logging.Logger.getLogger(JF_Citas.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Citas("", "").setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnActualizar;
    private javax.swing.JButton btnBuscar;
    private javax.swing.JButton btnCitasHoy;
    private javax.swing.JButton btnEliminar;
    private javax.swing.JButton btnFiltrar;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JButton btnNuevo;
    private javax.swing.JButton btnRegresar;
    private javax.swing.JComboBox<String> cmbEstado;
    private javax.swing.JComboBox<String> cmbFiltroEstado;
    private javax.swing.JComboBox<String> cmbHora;
    private javax.swing.JComboBox<String> cmbNutriologo;
    private javax.swing.JComboBox<String> cmbPaciente;
    private javax.swing.JComboBox<String> cmbTipo;
    private javax.swing.JLabel lblBuscar;
    private javax.swing.JLabel lblCosto;
    private javax.swing.JLabel lblDesde;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JLabel lblFecha;
    private javax.swing.JLabel lblFiltroEstado;
    private javax.swing.JLabel lblHasta;
    private javax.swing.JLabel lblHora;
    private javax.swing.JLabel lblIdCita;
    private javax.swing.JLabel lblMotivo;
    private javax.swing.JLabel lblNutriologo;
    private javax.swing.JLabel lblPaciente;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTipo;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JLabel lblTotalCitas;
    private javax.swing.JPanel pnlDatos;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlFiltros;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JScrollPane scrMotivo;
    private javax.swing.JScrollPane scrTabla;
    private javax.swing.JTable tblTabla;
    private javax.swing.JTextField txtBuscar;
    private javax.swing.JTextField txtCosto;
    private javax.swing.JTextField txtFecha;
    private javax.swing.JTextField txtFiltroDesde;
    private javax.swing.JTextField txtFiltroHasta;
    private javax.swing.JTextField txtIdCita;
    private javax.swing.JTextArea txtMotivo;
    // End of variables declaration//GEN-END:variables
}
