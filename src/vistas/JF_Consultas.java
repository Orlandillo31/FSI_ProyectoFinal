package vistas;

import conexion.Conexion2;
import conexion.Conexion2.ItemCombo;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.Locale;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;

/**
 * Consultas nutricionales: registra peso, estatura, IMC y medidas para el
 * seguimiento del paciente.
 */
public class JF_Consultas extends javax.swing.JFrame {

    private Conexion2 cnx;
    private String rolUsuario = "";
    private String idSesion = "";
    private String idConsultaSel = "";

    public JF_Consultas(String rol, String idUsuario) {
        initComponents();
        this.rolUsuario = rol;
        this.idSesion = idUsuario;

        cnx = new Conexion2();
        if (cnx.conectar("localhost", "nutrivida", "root", "") == 0) {
            JOptionPane.showMessageDialog(this, "Sin conexión a la base de datos");
        }

        cargarCombos();
        cargarTabla("");

        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            configurarModoPaciente();
        } else {
            nuevoRegistro();
        }
    }

    public void configurarModoPaciente() {
        lblTitulo.setText("Mi progreso");
        lblSubtitulo.setText("Consulta tu historial de peso, IMC y medidas");
        btnNuevo.setEnabled(false);
        btnGuardar.setEnabled(false);
        btnActualizar.setEnabled(false);
        btnEliminar.setEnabled(false);
        btnLimpiar.setEnabled(false);
        btnCalcularImc.setEnabled(false);
        cmbPaciente.setEnabled(false);
        cmbCita.setEnabled(false);
        txtFecha.setEnabled(false);
        txtPeso.setEnabled(false);
        txtEstatura.setEnabled(false);
        txtGrasa.setEnabled(false);
        txtCintura.setEnabled(false);
        txtCadera.setEnabled(false);
        txtPresion.setEnabled(false);
        txtNotas.setEnabled(false);
        txtBuscar.setEnabled(false);
        btnBuscar.setEnabled(false);

        seleccionarEnCombo(cmbPaciente, idSesion);
        cargarResumen(idSesion);
    }

    public Connection conectarBD() throws Exception {
        String url = "jdbc:mysql://localhost:3306/nutrivida?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
        return DriverManager.getConnection(url, "root", "");
    }

    // Llena el combo de pacientes usando ItemCombo
    public void cargarCombos() {
        try {
            Connection cn = conectarBD();
            DefaultComboBoxModel modeloPac = new DefaultComboBoxModel();
            PreparedStatement ps = cn.prepareStatement(
                    "SELECT id_paciente, CONCAT(nombre, ' ', ap_paterno, ' ', IFNULL(ap_materno, '')) AS nom FROM pacientes ORDER BY nombre");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                modeloPac.addElement(new ItemCombo(rs.getString("id_paciente"), rs.getString("nom").trim()));
            }
            cmbPaciente.setModel(modeloPac);
            rs.close();
            ps.close();
            cn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar pacientes: " + e.getMessage());
        }
    }

    // Llena las citas programadas del paciente seleccionado
    public void cargarCitasPaciente(String idPaciente) {
        try {
            Connection cn = conectarBD();
            DefaultComboBoxModel modeloCitas = new DefaultComboBoxModel();
            PreparedStatement ps = cn.prepareStatement(
                    "SELECT id_cita, CONCAT(id_cita, ' - ', fecha, ' ', TIME_FORMAT(hora, '%H:%i')) AS info "
                    + "FROM citas WHERE id_paciente = ? AND estado = 'Programada' ORDER BY fecha, hora");
            ps.setString(1, idPaciente);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                modeloCitas.addElement(new ItemCombo(rs.getString("id_cita"), rs.getString("info")));
            }
            cmbCita.setModel(modeloCitas);
            rs.close();
            ps.close();
            cn.close();

            mostrarFechaCita();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar citas: " + e.getMessage());
        }
    }

    public void mostrarFechaCita() {
        if (cmbCita.getSelectedItem() == null) {
            txtFecha.setText("");
            return;
        }
        ItemCombo cita = (ItemCombo) cmbCita.getSelectedItem();
        String fecha = cnx.obtenerDato("SELECT fecha FROM citas WHERE id_cita = '" + cita.getId() + "'");
        txtFecha.setText(fecha);
    }

    public void seleccionarEnCombo(javax.swing.JComboBox combo, String idBuscado) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            ItemCombo item = (ItemCombo) combo.getItemAt(i);
            if (item.getId().equals(idBuscado)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    // Genera el siguiente ID automático (ej. CON-043) igual que en JF_Citas
    public String generarSiguienteId() {
        String maxStr = cnx.obtenerDato("SELECT IFNULL(MAX(CAST(SUBSTRING(id_consulta, 5) AS UNSIGNED)), 0) FROM consultas");
        int num = 1;
        if (!maxStr.equals("")) {
            num = Integer.parseInt(maxStr) + 1;
        }
        String texto = "" + num;
        while (texto.length() < 3) {
            texto = "0" + texto;
        }
        return "CON-" + texto;
    }

    // Llena la tabla usando la vista evolucion_paciente
    public void cargarTabla(String buscar) {
        String sql = "SELECT co.id_consulta AS ID, "
                + "ep.paciente AS Paciente, "
                + "ep.fecha AS Fecha, "
                + "ep.peso_kg AS 'Peso (kg)', "
                + "ep.estatura_m AS Estatura, "
                + "ep.imc AS IMC, "
                + "ep.grasa_corporal AS '% Grasa', "
                + "ep.cintura_cm AS Cintura, "
                + "ep.cadera_cm AS Cadera, "
                + "ep.presion_arterial AS 'Presión' "
                + "FROM evolucion_paciente ep, citas c, consultas co "
                + "WHERE ep.id_paciente = c.id_paciente "
                + "AND ep.fecha = c.fecha "
                + "AND c.id_cita = co.id_cita ";

        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            sql = sql + "AND ep.id_paciente = '" + idSesion + "' ";
        }

        if (!buscar.equals("")) {
            sql = sql + "AND (ep.paciente LIKE '%" + buscar + "%' OR ep.id_paciente = '" + buscar + "') ";
        }

        sql = sql + "ORDER BY ep.fecha DESC";
        cnx.entablar(sql, tblTabla, 8, 20, 11, 9, 9, 8, 9, 9, 9, 8);
    }

    // Llena los datos del panel Resumen del paciente usando la vista evolucion_paciente
    public void cargarResumen(String idPaciente) {
        String total = cnx.obtenerDato("SELECT COUNT(*) FROM evolucion_paciente WHERE id_paciente = '" + idPaciente + "'");
        if (total.equals("") || total.equals("0")) {
            lblValorPesoInicial.setText("--");
            lblValorPesoActual.setText("--");
            lblValorDiferencia.setText("--");
            lblValorImcActual.setText("--");
            lblValorNumConsultas.setText("0");
            return;
        }

        String pesoIni = cnx.obtenerDato("SELECT peso_kg FROM evolucion_paciente WHERE id_paciente = '" + idPaciente + "' ORDER BY fecha ASC LIMIT 1");
        String pesoAct = cnx.obtenerDato("SELECT peso_kg FROM evolucion_paciente WHERE id_paciente = '" + idPaciente + "' ORDER BY fecha DESC LIMIT 1");
        String imcAct = cnx.obtenerDato("SELECT CONCAT(imc, ' (', clasificacion_imc, ')') FROM evolucion_paciente WHERE id_paciente = '" + idPaciente + "' ORDER BY fecha DESC LIMIT 1");

        double dif = Double.parseDouble(pesoAct) - Double.parseDouble(pesoIni);
        dif = Math.round(dif * 10.0) / 10.0;

        lblValorPesoInicial.setText(pesoIni + " kg");
        lblValorPesoActual.setText(pesoAct + " kg");
        lblValorDiferencia.setText(dif + " kg");
        lblValorImcActual.setText(imcAct);
        lblValorNumConsultas.setText(total);
    }

    public boolean calcularImc() {
        try {
            double peso = Double.parseDouble(txtPeso.getText().trim());
            double estatura = Double.parseDouble(txtEstatura.getText().trim());
            double imc = peso / (estatura * estatura);
            imc = Math.round(imc * 10.0) / 10.0;
            txtImc.setText("" + imc);

            String clasificacion;
            if (imc < 18.5) {
                clasificacion = "Bajo peso";
            } else if (imc < 25) {
                clasificacion = "Normal";
            } else if (imc < 30) {
                clasificacion = "Sobrepeso";
            } else {
                clasificacion = "Obesidad";
            }
            lblClasificacion.setText(clasificacion);
            return true;
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Escribe el peso (kg) y la estatura (m) con números. Ej: 70.5 y 1.68",
                    "Datos inválidos", JOptionPane.WARNING_MESSAGE);
            return false;
        }
    }

    public void seleccionarFila() {
        int fila = tblTabla.getSelectedRow();
        if (fila == -1) {
            return;
        }

        idConsultaSel = tblTabla.getValueAt(fila, 0).toString();
        try {
            Connection cn = conectarBD();
            String sql = "SELECT co.*, c.id_paciente, c.fecha, TIME_FORMAT(c.hora, '%H:%i') AS hora "
                    + "FROM consultas co, citas c WHERE co.id_cita = c.id_cita AND co.id_consulta = ?";
            if (rolUsuario.equalsIgnoreCase("Paciente")) {
                sql = sql + " AND c.id_paciente = ?";
            }

            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, idConsultaSel);
            if (rolUsuario.equalsIgnoreCase("Paciente")) {
                ps.setString(2, idSesion);
            }

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String idPac = rs.getString("id_paciente");
                seleccionarEnCombo(cmbPaciente, idPac);

                DefaultComboBoxModel modCita = new DefaultComboBoxModel();
                modCita.addElement(new ItemCombo(rs.getString("id_cita"),
                        rs.getString("id_cita") + " - " + rs.getString("fecha") + " " + rs.getString("hora")));
                cmbCita.setModel(modCita);

                txtFecha.setText(rs.getString("fecha"));
                txtPeso.setText(rs.getString("peso_kg"));
                txtEstatura.setText(rs.getString("estatura_m"));
                txtGrasa.setText(rs.getString("grasa_corporal"));
                txtCintura.setText(rs.getString("cintura_cm"));
                txtCadera.setText(rs.getString("cadera_cm"));
                txtPresion.setText(rs.getString("presion_arterial"));
                txtNotas.setText(rs.getString("notas"));

                calcularImc();
                cargarResumen(idPac);
            }
            rs.close();
            ps.close();
            cn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar consulta: " + e.getMessage());
        }
    }

    public void nuevoRegistro() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            return;
        }
        limpiarCampos();
        if (cmbPaciente.getItemCount() > 0) {
            cmbPaciente.setSelectedIndex(0);
            ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
            cargarCitasPaciente(pac.getId());
            cargarResumen(pac.getId());
        }
        txtPeso.requestFocus();
    }

    public void limpiarCampos() {
        idConsultaSel = "";
        txtFecha.setText("");
        txtPeso.setText("");
        txtEstatura.setText("");
        txtGrasa.setText("");
        txtCintura.setText("");
        txtCadera.setText("");
        txtPresion.setText("");
        txtImc.setText("");
        lblClasificacion.setText("");
        txtNotas.setText("");
        tblTabla.clearSelection();
    }

    public boolean validarCampos() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para registrar o modificar consultas.");
            return false;
        }
        if (cmbCita.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this, "Este paciente no tiene citas programadas.");
            return false;
        }
        if (txtPeso.getText().trim().equals("") || txtEstatura.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Por favor captura el peso y la estatura.");
            return false;
        }
        return calcularImc();
    }

    // Guarda usando el procedimiento almacenado registrar_consulta
    public void guardarConsulta() {
        if (!validarCampos()) {
            return;
        }

        String idConsulta = generarSiguienteId();
        ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
        ItemCombo cita = (ItemCombo) cmbCita.getSelectedItem();
        float peso = Float.parseFloat(txtPeso.getText().trim());
        float estatura = Float.parseFloat(txtEstatura.getText().trim());
        String presion = txtPresion.getText().trim();
        String notas = txtNotas.getText().trim();

        try {
            Connection cn = conectarBD();
            CallableStatement cs = cn.prepareCall("{CALL registrar_consulta(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}");
            cs.setString(1, idConsulta);
            cs.setString(2, cita.getId());
            cs.setFloat(3, peso);
            cs.setFloat(4, estatura);

            if (txtGrasa.getText().trim().equals("")) {
                cs.setObject(5, null);
            } else {
                cs.setFloat(5, Float.parseFloat(txtGrasa.getText().trim()));
            }

            if (txtCintura.getText().trim().equals("")) {
                cs.setObject(6, null);
            } else {
                cs.setFloat(6, Float.parseFloat(txtCintura.getText().trim()));
            }

            if (txtCadera.getText().trim().equals("")) {
                cs.setObject(7, null);
            } else {
                cs.setFloat(7, Float.parseFloat(txtCadera.getText().trim()));
            }

            cs.setString(8, presion);
            cs.setString(9, notas);
            cs.registerOutParameter(10, java.sql.Types.INTEGER);
            cs.registerOutParameter(11, java.sql.Types.VARCHAR);
            cs.execute();

            String mensaje = cs.getString(11);
            cs.close();
            cn.close();

            JOptionPane.showMessageDialog(this, mensaje);
            cargarTabla("");
            cargarCitasPaciente(pac.getId());
            cargarResumen(pac.getId());
            limpiarCampos();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al registrar consulta: " + e.getMessage());
        }
    }

    public void actualizarConsulta() {
        if (!validarCampos()) {
            return;
        }
        if (idConsultaSel.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero una consulta de la tabla.");
            return;
        }

        String sql = "UPDATE consultas SET peso_kg=?, estatura_m=?, grasa_corporal=?, "
                + "cintura_cm=?, cadera_cm=?, presion_arterial=?, notas=? WHERE id_consulta=?";
        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setFloat(1, Float.parseFloat(txtPeso.getText().trim()));
            ps.setFloat(2, Float.parseFloat(txtEstatura.getText().trim()));

            if (txtGrasa.getText().trim().equals("")) {
                ps.setObject(3, null);
            } else {
                ps.setFloat(3, Float.parseFloat(txtGrasa.getText().trim()));
            }

            if (txtCintura.getText().trim().equals("")) {
                ps.setObject(4, null);
            } else {
                ps.setFloat(4, Float.parseFloat(txtCintura.getText().trim()));
            }

            if (txtCadera.getText().trim().equals("")) {
                ps.setObject(5, null);
            } else {
                ps.setFloat(5, Float.parseFloat(txtCadera.getText().trim()));
            }

            ps.setString(6, txtPresion.getText().trim());
            ps.setString(7, txtNotas.getText().trim());
            ps.setString(8, idConsultaSel);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Consulta actualizada correctamente.");
            cargarTabla("");
            ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
            cargarResumen(pac.getId());
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al actualizar consulta: " + e.getMessage());
        }
    }

    public void eliminarConsulta() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para eliminar consultas.");
            return;
        }
        if (idConsultaSel.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero una consulta de la tabla.");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this, "¿Deseas eliminar la consulta " + idConsultaSel + "?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement("DELETE FROM consultas WHERE id_consulta = ?");
            ps.setString(1, idConsultaSel);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Consulta eliminada.");
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al eliminar consulta: " + e.getMessage());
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
        lblPaciente = new javax.swing.JLabel();
        cmbPaciente = new javax.swing.JComboBox<>();
        lblCita = new javax.swing.JLabel();
        cmbCita = new javax.swing.JComboBox<>();
        lblFecha = new javax.swing.JLabel();
        txtFecha = new javax.swing.JTextField();
        lblPeso = new javax.swing.JLabel();
        txtPeso = new javax.swing.JTextField();
        lblEstatura = new javax.swing.JLabel();
        txtEstatura = new javax.swing.JTextField();
        lblGrasa = new javax.swing.JLabel();
        txtGrasa = new javax.swing.JTextField();
        lblCintura = new javax.swing.JLabel();
        txtCintura = new javax.swing.JTextField();
        lblCadera = new javax.swing.JLabel();
        txtCadera = new javax.swing.JTextField();
        lblPresion = new javax.swing.JLabel();
        txtPresion = new javax.swing.JTextField();
        btnCalcularImc = new javax.swing.JButton();
        txtImc = new javax.swing.JTextField();
        lblClasificacion = new javax.swing.JLabel();
        lblNotas = new javax.swing.JLabel();
        scrNotas = new javax.swing.JScrollPane();
        txtNotas = new javax.swing.JTextArea();
        pnlResumen = new javax.swing.JPanel();
        lblPesoInicial = new javax.swing.JLabel();
        lblValorPesoInicial = new javax.swing.JLabel();
        lblPesoActual = new javax.swing.JLabel();
        lblValorPesoActual = new javax.swing.JLabel();
        lblDiferencia = new javax.swing.JLabel();
        lblValorDiferencia = new javax.swing.JLabel();
        lblImcActual = new javax.swing.JLabel();
        lblValorImcActual = new javax.swing.JLabel();
        lblNumConsultas = new javax.swing.JLabel();
        lblValorNumConsultas = new javax.swing.JLabel();
        btnHistorial = new javax.swing.JButton();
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
        setTitle("NutriVida - Consultas y seguimiento");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(1000, 660));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("Consultas y seguimiento");
        pnlEncabezado.add(lblTitulo);
        lblTitulo.setBounds(25, 10, 650, 35);

        lblSubtitulo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitulo.setForeground(new java.awt.Color(206, 190, 227));
        lblSubtitulo.setText("Registro de medidas del paciente en cada consulta");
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
        pnlDatos.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Datos de la consulta", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlDatos.setLayout(null);

        lblPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPaciente.setForeground(new java.awt.Color(51, 51, 51));
        lblPaciente.setText("Paciente");
        pnlDatos.add(lblPaciente);
        lblPaciente.setBounds(20, 35, 95, 20);

        cmbPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbPaciente.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccionar paciente" }));
        cmbPaciente.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbPacienteActionPerformed(evt);
            }
        });
        pnlDatos.add(cmbPaciente);
        cmbPaciente.setBounds(120, 30, 190, 30);

        lblCita.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCita.setForeground(new java.awt.Color(51, 51, 51));
        lblCita.setText("Cita");
        pnlDatos.add(lblCita);
        lblCita.setBounds(20, 73, 95, 20);

        cmbCita.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbCita.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccionar cita" }));
        cmbCita.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbCitaActionPerformed(evt);
            }
        });
        pnlDatos.add(cmbCita);
        cmbCita.setBounds(120, 68, 190, 30);

        lblFecha.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFecha.setForeground(new java.awt.Color(51, 51, 51));
        lblFecha.setText("Fecha");
        pnlDatos.add(lblFecha);
        lblFecha.setBounds(20, 111, 95, 20);

        txtFecha.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFecha.setToolTipText("Formato aaaa-mm-dd");
        pnlDatos.add(txtFecha);
        txtFecha.setBounds(120, 106, 190, 30);

        lblPeso.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPeso.setForeground(new java.awt.Color(51, 51, 51));
        lblPeso.setText("Peso (kg)");
        pnlDatos.add(lblPeso);
        lblPeso.setBounds(20, 149, 95, 20);

        txtPeso.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtPeso);
        txtPeso.setBounds(120, 144, 190, 30);

        lblEstatura.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEstatura.setForeground(new java.awt.Color(51, 51, 51));
        lblEstatura.setText("Estatura (m)");
        pnlDatos.add(lblEstatura);
        lblEstatura.setBounds(20, 187, 95, 20);

        txtEstatura.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtEstatura);
        txtEstatura.setBounds(120, 182, 190, 30);

        lblGrasa.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblGrasa.setForeground(new java.awt.Color(51, 51, 51));
        lblGrasa.setText("% Grasa");
        pnlDatos.add(lblGrasa);
        lblGrasa.setBounds(330, 35, 95, 20);

        txtGrasa.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtGrasa);
        txtGrasa.setBounds(430, 30, 185, 30);

        lblCintura.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCintura.setForeground(new java.awt.Color(51, 51, 51));
        lblCintura.setText("Cintura (cm)");
        pnlDatos.add(lblCintura);
        lblCintura.setBounds(330, 73, 95, 20);

        txtCintura.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCintura);
        txtCintura.setBounds(430, 68, 185, 30);

        lblCadera.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCadera.setForeground(new java.awt.Color(51, 51, 51));
        lblCadera.setText("Cadera (cm)");
        pnlDatos.add(lblCadera);
        lblCadera.setBounds(330, 111, 95, 20);

        txtCadera.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCadera);
        txtCadera.setBounds(430, 106, 185, 30);

        lblPresion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPresion.setForeground(new java.awt.Color(51, 51, 51));
        lblPresion.setText("Presión art.");
        pnlDatos.add(lblPresion);
        lblPresion.setBounds(330, 149, 95, 20);

        txtPresion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtPresion.setToolTipText("Ej. 120/80");
        pnlDatos.add(txtPresion);
        txtPresion.setBounds(430, 144, 185, 30);

        btnCalcularImc.setBackground(new java.awt.Color(104, 159, 56));
        btnCalcularImc.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnCalcularImc.setForeground(new java.awt.Color(255, 255, 255));
        btnCalcularImc.setText("Calcular IMC");
        btnCalcularImc.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnCalcularImc.setFocusPainted(false);
        btnCalcularImc.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCalcularImcActionPerformed(evt);
            }
        });
        pnlDatos.add(btnCalcularImc);
        btnCalcularImc.setBounds(330, 182, 120, 32);

        txtImc.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtImc.setEditable(false);
        txtImc.setBackground(new java.awt.Color(238, 238, 238));
        pnlDatos.add(txtImc);
        txtImc.setBounds(460, 182, 70, 32);

        lblClasificacion.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblClasificacion.setForeground(new java.awt.Color(104, 159, 56));
        pnlDatos.add(lblClasificacion);
        lblClasificacion.setBounds(535, 188, 95, 20);

        lblNotas.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNotas.setForeground(new java.awt.Color(51, 51, 51));
        lblNotas.setText("Notas");
        pnlDatos.add(lblNotas);
        lblNotas.setBounds(20, 228, 95, 20);

        txtNotas.setColumns(20);
        txtNotas.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtNotas.setLineWrap(true);
        txtNotas.setRows(2);
        txtNotas.setWrapStyleWord(true);
        scrNotas.setViewportView(txtNotas);

        pnlDatos.add(scrNotas);
        scrNotas.setBounds(120, 222, 495, 46);

        pnlFondo.add(pnlDatos);
        pnlDatos.setBounds(20, 90, 640, 280);

        pnlResumen.setBackground(new java.awt.Color(255, 255, 255));
        pnlResumen.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Resumen del paciente", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlResumen.setLayout(null);

        lblPesoInicial.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPesoInicial.setForeground(new java.awt.Color(51, 51, 51));
        lblPesoInicial.setText("Peso inicial (kg)");
        pnlResumen.add(lblPesoInicial);
        lblPesoInicial.setBounds(20, 40, 150, 20);

        lblValorPesoInicial.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblValorPesoInicial.setForeground(new java.awt.Color(42, 22, 66));
        lblValorPesoInicial.setText("--");
        lblValorPesoInicial.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        pnlResumen.add(lblValorPesoInicial);
        lblValorPesoInicial.setBounds(170, 40, 110, 20);

        lblPesoActual.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPesoActual.setForeground(new java.awt.Color(51, 51, 51));
        lblPesoActual.setText("Peso actual (kg)");
        pnlResumen.add(lblPesoActual);
        lblPesoActual.setBounds(20, 75, 150, 20);

        lblValorPesoActual.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblValorPesoActual.setForeground(new java.awt.Color(42, 22, 66));
        lblValorPesoActual.setText("--");
        lblValorPesoActual.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        pnlResumen.add(lblValorPesoActual);
        lblValorPesoActual.setBounds(170, 75, 110, 20);

        lblDiferencia.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDiferencia.setForeground(new java.awt.Color(51, 51, 51));
        lblDiferencia.setText("Diferencia (kg)");
        pnlResumen.add(lblDiferencia);
        lblDiferencia.setBounds(20, 110, 150, 20);

        lblValorDiferencia.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblValorDiferencia.setForeground(new java.awt.Color(42, 22, 66));
        lblValorDiferencia.setText("--");
        lblValorDiferencia.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        pnlResumen.add(lblValorDiferencia);
        lblValorDiferencia.setBounds(170, 110, 110, 20);

        lblImcActual.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblImcActual.setForeground(new java.awt.Color(51, 51, 51));
        lblImcActual.setText("IMC actual");
        pnlResumen.add(lblImcActual);
        lblImcActual.setBounds(20, 145, 150, 20);

        lblValorImcActual.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblValorImcActual.setForeground(new java.awt.Color(42, 22, 66));
        lblValorImcActual.setText("--");
        lblValorImcActual.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        pnlResumen.add(lblValorImcActual);
        lblValorImcActual.setBounds(170, 145, 110, 20);

        lblNumConsultas.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNumConsultas.setForeground(new java.awt.Color(51, 51, 51));
        lblNumConsultas.setText("Consultas realizadas");
        pnlResumen.add(lblNumConsultas);
        lblNumConsultas.setBounds(20, 180, 150, 20);

        lblValorNumConsultas.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblValorNumConsultas.setForeground(new java.awt.Color(42, 22, 66));
        lblValorNumConsultas.setText("--");
        lblValorNumConsultas.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        pnlResumen.add(lblValorNumConsultas);
        lblValorNumConsultas.setBounds(170, 180, 110, 20);

        btnHistorial.setBackground(new java.awt.Color(42, 22, 66));
        btnHistorial.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnHistorial.setForeground(new java.awt.Color(255, 255, 255));
        btnHistorial.setText("Ver historial del paciente");
        btnHistorial.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnHistorial.setFocusPainted(false);
        btnHistorial.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHistorialActionPerformed(evt);
            }
        });
        pnlResumen.add(btnHistorial);
        btnHistorial.setBounds(20, 220, 260, 36);

        pnlFondo.add(pnlResumen);
        pnlResumen.setBounds(680, 90, 300, 280);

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
                "ID", "Paciente", "Fecha", "Peso (kg)", "Estatura", "IMC", "% Grasa", "Cintura"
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

    private void btnCalcularImcActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCalcularImcActionPerformed
        calcularImc();
    }//GEN-LAST:event_btnCalcularImcActionPerformed

    private void btnNuevoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNuevoActionPerformed
        nuevoRegistro();
    }//GEN-LAST:event_btnNuevoActionPerformed

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        guardarConsulta();
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizarConsulta();
    }//GEN-LAST:event_btnActualizarActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        eliminarConsulta();
    }//GEN-LAST:event_btnEliminarActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiarCampos();
    }//GEN-LAST:event_btnLimpiarActionPerformed

    private void btnBuscarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBuscarActionPerformed
        cargarTabla(txtBuscar.getText().trim());
    }//GEN-LAST:event_btnBuscarActionPerformed

    private void btnHistorialActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHistorialActionPerformed
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            cargarTabla("");
            cargarResumen(idSesion);
        } else if (cmbPaciente.getSelectedItem() != null) {
            ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
            cargarTabla(pac.getId());
            cargarResumen(pac.getId());
        }
    }//GEN-LAST:event_btnHistorialActionPerformed

    private void cmbPacienteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbPacienteActionPerformed
        if (!rolUsuario.equalsIgnoreCase("Paciente") && cmbPaciente.getSelectedItem() != null) {
            ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
            cargarCitasPaciente(pac.getId());
            cargarResumen(pac.getId());
        }
    }//GEN-LAST:event_cmbPacienteActionPerformed

    private void cmbCitaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbCitaActionPerformed
        mostrarFechaCita();
    }//GEN-LAST:event_cmbCitaActionPerformed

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
            java.util.logging.Logger.getLogger(JF_Consultas.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Consultas("", "").setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnActualizar;
    private javax.swing.JButton btnBuscar;
    private javax.swing.JButton btnCalcularImc;
    private javax.swing.JButton btnEliminar;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnHistorial;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JButton btnNuevo;
    private javax.swing.JButton btnRegresar;
    private javax.swing.JComboBox<String> cmbCita;
    private javax.swing.JComboBox<String> cmbPaciente;
    private javax.swing.JLabel lblBuscar;
    private javax.swing.JLabel lblCadera;
    private javax.swing.JLabel lblCintura;
    private javax.swing.JLabel lblCita;
    private javax.swing.JLabel lblClasificacion;
    private javax.swing.JLabel lblDiferencia;
    private javax.swing.JLabel lblEstatura;
    private javax.swing.JLabel lblFecha;
    private javax.swing.JLabel lblGrasa;
    private javax.swing.JLabel lblImcActual;
    private javax.swing.JLabel lblNotas;
    private javax.swing.JLabel lblNumConsultas;
    private javax.swing.JLabel lblPaciente;
    private javax.swing.JLabel lblPeso;
    private javax.swing.JLabel lblPesoActual;
    private javax.swing.JLabel lblPesoInicial;
    private javax.swing.JLabel lblPresion;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JLabel lblValorDiferencia;
    private javax.swing.JLabel lblValorImcActual;
    private javax.swing.JLabel lblValorNumConsultas;
    private javax.swing.JLabel lblValorPesoActual;
    private javax.swing.JLabel lblValorPesoInicial;
    private javax.swing.JPanel pnlDatos;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JPanel pnlResumen;
    private javax.swing.JScrollPane scrNotas;
    private javax.swing.JScrollPane scrTabla;
    private javax.swing.JTable tblTabla;
    private javax.swing.JTextField txtBuscar;
    private javax.swing.JTextField txtCadera;
    private javax.swing.JTextField txtCintura;
    private javax.swing.JTextField txtEstatura;
    private javax.swing.JTextField txtFecha;
    private javax.swing.JTextField txtGrasa;
    private javax.swing.JTextField txtImc;
    private javax.swing.JTextArea txtNotas;
    private javax.swing.JTextField txtPeso;
    private javax.swing.JTextField txtPresion;
    // End of variables declaration//GEN-END:variables
}
