package vistas;

import conexion.Conexion2;
import conexion.Conexion2.ItemCombo;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;
/**
 * Planes alimenticios: encabezado del plan y detalle de alimentos por tiempo de comida.
 */
public class JF_Planes extends javax.swing.JFrame {

    private Conexion2 cnx;
    private String rolUsuario = "";
    private String idSesion = "";
    
    public JF_Planes(String rol, String idUsuario) {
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
            if (rolUsuario.equalsIgnoreCase("Nutriólogo") || rolUsuario.equalsIgnoreCase("Nutriologo")) {
                seleccionarEnCombo(cmbNutriologo, idSesion);
            }
        }
    }
    
    public void configurarModoPaciente() {
        lblTitulo.setText("Mi plan");
        lblSubtitulo.setText("Consulta tu plan alimenticio y los alimentos asignados");
        btnNuevo.setEnabled(false);
        btnGuardar.setEnabled(false);
        btnActualizar.setEnabled(false);
        btnEliminar.setEnabled(false);
        btnLimpiar.setEnabled(false);
        btnAgregarAlimento.setEnabled(false);
        btnQuitarAlimento.setEnabled(false);

        cmbPaciente.setEnabled(false);
        cmbNutriologo.setEnabled(false);
        cmbObjetivo.setEnabled(false);
        txtCalorias.setEnabled(false);
        txtFechaInicio.setEnabled(false);
        txtFechaFin.setEnabled(false);

        cmbTiempoComida.setEnabled(false);
        cmbAlimento.setEnabled(false);
        txtPorcion.setEnabled(false);

        txtBuscar.setEnabled(false);
        btnBuscar.setEnabled(false);

        seleccionarEnCombo(cmbPaciente, idSesion);

        // Carga automáticamente el plan asignado al paciente si existe
        if (tblTabla.getRowCount() > 0) {
            tblTabla.setRowSelectionInterval(0, 0);
            seleccionarFila();
        }
    }

    public Connection conectarBD() throws Exception {
        String url = "jdbc:mysql://localhost:3306/nutrivida?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
        return DriverManager.getConnection(url, "root", "");
    }

    // Llena los combos usando ItemCombo sin modificar el Design
    public void cargarCombos() {
        try {
            Connection cn = conectarBD();

            // 1. Pacientes
            DefaultComboBoxModel modeloPac = new DefaultComboBoxModel();
            PreparedStatement psPac = cn.prepareStatement(
                    "SELECT id_paciente, CONCAT(nombre, ' ', ap_paterno, ' ', IFNULL(ap_materno, '')) AS nom FROM pacientes ORDER BY nombre");
            ResultSet rsPac = psPac.executeQuery();
            while (rsPac.next()) {
                modeloPac.addElement(new ItemCombo(rsPac.getString("id_paciente"), rsPac.getString("nom").trim()));
            }
            cmbPaciente.setModel(modeloPac);
            rsPac.close();
            psPac.close();

            // 2. Nutriólogos activos
            DefaultComboBoxModel modeloNut = new DefaultComboBoxModel();
            PreparedStatement psNut = cn.prepareStatement(
                    "SELECT id_usuario, CONCAT(nombre, ' ', apellidos) AS nom FROM usuarios WHERE id_rol = 'NUT-02' AND estado = 'Activo' ORDER BY nombre");
            ResultSet rsNut = psNut.executeQuery();
            while (rsNut.next()) {
                modeloNut.addElement(new ItemCombo(rsNut.getString("id_usuario"), rsNut.getString("nom").trim()));
            }
            cmbNutriologo.setModel(modeloNut);
            rsNut.close();
            psNut.close();

            // 3. Alimentos
            DefaultComboBoxModel modeloAli = new DefaultComboBoxModel();
            PreparedStatement psAli = cn.prepareStatement(
                    "SELECT id_alimento, CONCAT(nombre, ' (', porcion_g, 'g)') AS nom FROM alimentos ORDER BY nombre");
            ResultSet rsAli = psAli.executeQuery();
            while (rsAli.next()) {
                modeloAli.addElement(new ItemCombo(rsAli.getString("id_alimento"), rsAli.getString("nom")));
            }
            cmbAlimento.setModel(modeloAli);
            rsAli.close();
            psAli.close();

            // 4. Objetivos reales de la base de datos
            DefaultComboBoxModel modeloObj = new DefaultComboBoxModel();
            modeloObj.addElement("Pérdida de peso");
            modeloObj.addElement("Mantenimiento de peso");
            modeloObj.addElement("Aumento de masa muscular");
            modeloObj.addElement("Control de glucosa");
            modeloObj.addElement("Control de hipertensión");
            modeloObj.addElement("Reducción de colesterol");
            modeloObj.addElement("Alimentación vegetariana");
            cmbObjetivo.setModel(modeloObj);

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

    // Genera el siguiente ID automático (ej. PLN-021)
    public void generarSiguienteIdPlan() {
        String maxStr = cnx.obtenerDato("SELECT IFNULL(MAX(CAST(SUBSTRING(id_plan, 5) AS UNSIGNED)), 0) FROM planes_alimenticios");
        int num = 1;
        if (!maxStr.equals("")) {
            num = Integer.parseInt(maxStr) + 1;
        }
        String texto = "" + num;
        while (texto.length() < 3) {
            texto = "0" + texto;
        }
        txtIdPlan.setText("PLN-" + texto);
    }

    // Genera el siguiente ID para detalle_plan (ej. DET-365)
    public String generarSiguienteIdDetalle() {
        String maxStr = cnx.obtenerDato("SELECT IFNULL(MAX(CAST(SUBSTRING(id_detalle, 5) AS UNSIGNED)), 0) FROM detalle_plan");
        int num = 1;
        if (!maxStr.equals("")) {
            num = Integer.parseInt(maxStr) + 1;
        }
        String texto = "" + num;
        while (texto.length() < 3) {
            texto = "0" + texto;
        }
        return "DET-" + texto;
    }

    // Llena la tabla maestra de planes alimenticios
    public void cargarTabla(String buscar) {
        String sql = "SELECT pl.id_plan AS ID, "
                + "CONCAT(p.nombre, ' ', p.ap_paterno) AS Paciente, "
                + "CONCAT(u.nombre, ' ', u.apellidos) AS Nutriólogo, "
                + "pl.objetivo AS Objetivo, "
                + "pl.calorias_diarias AS Kcal, "
                + "pl.fecha_inicio AS Inicio, "
                + "IFNULL(pl.fecha_fin, 'Vigente') AS Fin "
                + "FROM planes_alimenticios pl, pacientes p, usuarios u "
                + "WHERE pl.id_paciente = p.id_paciente "
                + "AND pl.id_nutriologo = u.id_usuario ";

        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            sql = sql + "AND pl.id_paciente = '" + idSesion + "' ";
        }

        if (!buscar.equals("")) {
            sql = sql + "AND (CONCAT(p.nombre, ' ', p.ap_paterno) LIKE '%" + buscar + "%' "
                    + "OR pl.id_plan LIKE '%" + buscar + "%' "
                    + "OR pl.objetivo LIKE '%" + buscar + "%') ";
        }

        sql = sql + "ORDER BY pl.id_plan DESC";
        cnx.entablar(sql, tblTabla, 10, 22, 20, 20, 8, 10, 10);
    }

    // Llena la tabla detalle usando la vista plan_detalle y calcula el total usando totales_plan
    public void cargarDetallePlan(String idPlan) {
        String sql = "SELECT tiempo_comida AS Tiempo, "
                + "alimento AS Alimento, "
                + "porcion_g AS 'Porción (g)', "
                + "calorias AS Kcal "
                + "FROM plan_detalle "
                + "WHERE id_plan = '" + idPlan + "' "
                + "ORDER BY FIELD(tiempo_comida, 'Desayuno', 'Colación matutina', 'Comida', 'Colación vespertina', 'Cena')";

        cnx.entablar(sql, tblDetalle, 26, 42, 16, 16);
        calcularTotalCalorias(idPlan);
    }

    // Calcula dinámicamente las calorías del plan usando la vista totales_plan
    public void calcularTotalCalorias(String idPlan) {
        String totalKcal = cnx.obtenerDato("SELECT calorias_plan FROM totales_plan WHERE id_plan = '" + idPlan + "'");
        String metaKcal = cnx.obtenerDato("SELECT calorias_meta FROM totales_plan WHERE id_plan = '" + idPlan + "'");

        if (totalKcal.equals("")) {
            lblTotalKcal.setText("Total: 0 kcal");
        } else {
            lblTotalKcal.setText("Total: " + totalKcal + " / " + metaKcal + " kcal");
        }
    }

    public void seleccionarFila() {
        int fila = tblTabla.getSelectedRow();
        if (fila == -1) {
            return;
        }

        String idPlan = tblTabla.getValueAt(fila, 0).toString();
        try {
            Connection cn = conectarBD();
            String sql = "SELECT * FROM planes_alimenticios WHERE id_plan = ?";
            if (rolUsuario.equalsIgnoreCase("Paciente")) {
                sql = "SELECT * FROM planes_alimenticios WHERE id_plan = ? AND id_paciente = ?";
            }

            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, idPlan);
            if (rolUsuario.equalsIgnoreCase("Paciente")) {
                ps.setString(2, idSesion);
            }

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                txtIdPlan.setText(rs.getString("id_plan"));
                seleccionarEnCombo(cmbPaciente, rs.getString("id_paciente"));
                seleccionarEnCombo(cmbNutriologo, rs.getString("id_nutriologo"));
                cmbObjetivo.setSelectedItem(rs.getString("objetivo"));
                txtCalorias.setText(rs.getString("calorias_diarias"));
                txtFechaInicio.setText(rs.getString("fecha_inicio"));

                String fechaFin = rs.getString("fecha_fin");
                if (fechaFin == null) {
                    txtFechaFin.setText("");
                } else {
                    txtFechaFin.setText(fechaFin);
                }

                cargarDetallePlan(idPlan);
            }
            rs.close();
            ps.close();
            cn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar plan: " + e.getMessage());
        }
    }

    public void nuevoRegistro() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            return;
        }
        limpiarCampos();
        generarSiguienteIdPlan();
        txtFechaInicio.setText(LocalDate.now().toString());
        txtCalorias.setText("1500");
        txtCalorias.requestFocus();
    }

    public void limpiarCampos() {
        txtIdPlan.setText("");
        if (cmbPaciente.getItemCount() > 0) {
            cmbPaciente.setSelectedIndex(0);
        }
        if (cmbNutriologo.getItemCount() > 0) {
            cmbNutriologo.setSelectedIndex(0);
        }
        cmbObjetivo.setSelectedIndex(0);
        txtCalorias.setText("");
        txtFechaInicio.setText("");
        txtFechaFin.setText("");
        txtPorcion.setText("");
        lblTotalKcal.setText("Total: 0 kcal");
        tblTabla.clearSelection();

        // Limpia la tabla detalle
        cnx.entablar("SELECT tiempo_comida AS Tiempo, alimento AS Alimento, porcion_g AS 'Porción (g)', calorias AS Kcal FROM plan_detalle WHERE 1=0",
                tblDetalle, 26, 42, 16, 16);
    }

    public boolean validarCamposPlan() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para crear o modificar planes.");
            return false;
        }
        if (txtIdPlan.getText().trim().equals("") || txtCalorias.getText().trim().equals("") || txtFechaInicio.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Captura las calorías diarias y la fecha de inicio (aaaa-mm-dd).");
            return false;
        }
        if (cmbPaciente.getSelectedItem() == null || cmbNutriologo.getSelectedItem() == null) {
            JOptionPane.showMessageDialog(this, "Selecciona un paciente y un nutriólogo.");
            return false;
        }
        return true;
    }

    public void guardarPlan() {
        if (!validarCamposPlan()) {
            return;
        }

        String idPlan = txtIdPlan.getText().trim();
        ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
        ItemCombo nut = (ItemCombo) cmbNutriologo.getSelectedItem();
        String objetivo = cmbObjetivo.getSelectedItem().toString();
        int calorias = Integer.parseInt(txtCalorias.getText().trim());
        String fechaInicio = txtFechaInicio.getText().trim();
        String fechaFin = txtFechaFin.getText().trim();

        String sql = "INSERT INTO planes_alimenticios (id_plan, id_paciente, id_nutriologo, objetivo, calorias_diarias, fecha_inicio, fecha_fin) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, idPlan);
            ps.setString(2, pac.getId());
            ps.setString(3, nut.getId());
            ps.setString(4, objetivo);
            ps.setInt(5, calorias);
            ps.setString(6, fechaInicio);

            if (fechaFin.equals("")) {
                ps.setObject(7, null);
            } else {
                ps.setString(7, fechaFin);
            }

            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Plan registrado correctamente. Ahora puedes agregar alimentos en el panel derecho.");
            cargarTabla("");
            cargarDetallePlan(idPlan);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al guardar plan: " + e.getMessage());
        }
    }

    public void actualizarPlan() {
        if (!validarCamposPlan()) {
            return;
        }

        String idPlan = txtIdPlan.getText().trim();
        String existe = cnx.obtenerDato("SELECT COUNT(*) FROM planes_alimenticios WHERE id_plan = '" + idPlan + "'");
        if (existe.equals("0") || existe.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un plan existente de la tabla.");
            return;
        }

        ItemCombo pac = (ItemCombo) cmbPaciente.getSelectedItem();
        ItemCombo nut = (ItemCombo) cmbNutriologo.getSelectedItem();
        String objetivo = cmbObjetivo.getSelectedItem().toString();
        int calorias = Integer.parseInt(txtCalorias.getText().trim());
        String fechaInicio = txtFechaInicio.getText().trim();
        String fechaFin = txtFechaFin.getText().trim();

        String sql = "UPDATE planes_alimenticios SET id_paciente=?, id_nutriologo=?, objetivo=?, "
                + "calorias_diarias=?, fecha_inicio=?, fecha_fin=? WHERE id_plan=?";
        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, pac.getId());
            ps.setString(2, nut.getId());
            ps.setString(3, objetivo);
            ps.setInt(4, calorias);
            ps.setString(5, fechaInicio);

            if (fechaFin.equals("")) {
                ps.setObject(6, null);
            } else {
                ps.setString(6, fechaFin);
            }

            ps.setString(7, idPlan);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Plan actualizado correctamente.");
            cargarTabla("");
            calcularTotalCalorias(idPlan);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al actualizar plan: " + e.getMessage());
        }
    }

    public void eliminarPlan() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para eliminar planes.");
            return;
        }

        String idPlan = txtIdPlan.getText().trim();
        String existe = cnx.obtenerDato("SELECT COUNT(*) FROM planes_alimenticios WHERE id_plan = '" + idPlan + "'");
        if (existe.equals("0") || existe.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un plan de la tabla.");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this, "¿Deseas eliminar el plan " + idPlan + " y todos sus alimentos?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement("DELETE FROM planes_alimenticios WHERE id_plan = ?");
            ps.setString(1, idPlan);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Plan eliminado correctamente.");
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al eliminar plan: " + e.getMessage());
        }
    }

    // Agrega un alimento al plan usando el procedimiento almacenado agregar_alimento_plan
    public void agregarAlimento() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para modificar el plan.");
            return;
        }

        String idPlan = txtIdPlan.getText().trim();
        String existePlan = cnx.obtenerDato("SELECT COUNT(*) FROM planes_alimenticios WHERE id_plan = '" + idPlan + "'");
        if (existePlan.equals("0") || existePlan.equals("")) {
            JOptionPane.showMessageDialog(this, "Primero guarda el plan (botón Guardar) o selecciona uno de la tabla antes de agregar alimentos.");
            return;
        }

        if (txtPorcion.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Escribe la porción en gramos.");
            return;
        }

        String idDetalle = generarSiguienteIdDetalle();
        String tiempo = cmbTiempoComida.getSelectedItem().toString();
        ItemCombo ali = (ItemCombo) cmbAlimento.getSelectedItem();

        try {
            float porcion = Float.parseFloat(txtPorcion.getText().trim());
            if (porcion <= 0) {
                JOptionPane.showMessageDialog(this, "La porción debe ser mayor a cero.");
                return;
            }

            Connection cn = conectarBD();
            CallableStatement cs = cn.prepareCall("{CALL agregar_alimento_plan(?, ?, ?, ?, ?, ?, ?)}");
            cs.setString(1, idDetalle);
            cs.setString(2, idPlan);
            cs.setString(3, tiempo);
            cs.setString(4, ali.getId());
            cs.setFloat(5, porcion);
            cs.registerOutParameter(6, java.sql.Types.INTEGER);
            cs.registerOutParameter(7, java.sql.Types.VARCHAR);
            cs.execute();

            String mensaje = cs.getString(7);
            cs.close();
            cn.close();

            JOptionPane.showMessageDialog(this, mensaje);
            txtPorcion.setText("");
            cargarDetallePlan(idPlan);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "La porción debe ser un número válido (ej. 100).");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al agregar alimento: " + e.getMessage());
        }
    }

    // Quita el alimento seleccionado de la tabla detalle_plan
    public void quitarAlimento() {
        if (rolUsuario.equalsIgnoreCase("Paciente")) {
            JOptionPane.showMessageDialog(this, "No tienes permisos para modificar el plan.");
            return;
        }

        String idPlan = txtIdPlan.getText().trim();
        int fila = tblDetalle.getSelectedRow();
        if (idPlan.equals("") || fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona un alimento de la tabla de detalle para quitarlo.");
            return;
        }

        String tiempo = tblDetalle.getValueAt(fila, 0).toString();
        String nombreAlimento = tblDetalle.getValueAt(fila, 1).toString();
        String idAlimento = cnx.obtenerDato("SELECT id_alimento FROM alimentos WHERE nombre = '" + nombreAlimento + "'");

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(
                    "DELETE FROM detalle_plan WHERE id_plan = ? AND tiempo_comida = ? AND id_alimento = ?");
            ps.setString(1, idPlan);
            ps.setString(2, tiempo);
            ps.setString(3, idAlimento);
            ps.executeUpdate();
            ps.close();
            cn.close();

            cargarDetallePlan(idPlan);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al quitar alimento: " + e.getMessage());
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
        lblIdPlan = new javax.swing.JLabel();
        txtIdPlan = new javax.swing.JTextField();
        lblPaciente = new javax.swing.JLabel();
        cmbPaciente = new javax.swing.JComboBox<>();
        lblNutriologo = new javax.swing.JLabel();
        cmbNutriologo = new javax.swing.JComboBox<>();
        lblObjetivo = new javax.swing.JLabel();
        cmbObjetivo = new javax.swing.JComboBox<>();
        lblCalorias = new javax.swing.JLabel();
        txtCalorias = new javax.swing.JTextField();
        lblFechaInicio = new javax.swing.JLabel();
        txtFechaInicio = new javax.swing.JTextField();
        txtFechaFin = new javax.swing.JTextField();
        pnlDetalle = new javax.swing.JPanel();
        lblTiempo = new javax.swing.JLabel();
        cmbTiempoComida = new javax.swing.JComboBox<>();
        lblAlimento = new javax.swing.JLabel();
        cmbAlimento = new javax.swing.JComboBox<>();
        lblPorcion = new javax.swing.JLabel();
        txtPorcion = new javax.swing.JTextField();
        btnAgregarAlimento = new javax.swing.JButton();
        scrDetalle = new javax.swing.JScrollPane();
        tblDetalle = new javax.swing.JTable();
        btnQuitarAlimento = new javax.swing.JButton();
        lblTotalKcal = new javax.swing.JLabel();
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
        setTitle("NutriVida - Planes alimenticios");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(1000, 660));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("Planes alimenticios");
        pnlEncabezado.add(lblTitulo);
        lblTitulo.setBounds(25, 10, 650, 35);

        lblSubtitulo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitulo.setForeground(new java.awt.Color(206, 190, 227));
        lblSubtitulo.setText("Diseño del plan de alimentación de cada paciente");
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
        pnlDatos.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Datos del plan", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlDatos.setLayout(null);

        lblIdPlan.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdPlan.setForeground(new java.awt.Color(51, 51, 51));
        lblIdPlan.setText("ID plan");
        pnlDatos.add(lblIdPlan);
        lblIdPlan.setBounds(20, 35, 95, 20);

        txtIdPlan.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtIdPlan.setEditable(false);
        txtIdPlan.setBackground(new java.awt.Color(238, 238, 238));
        txtIdPlan.setToolTipText("Se genera automáticamente");
        pnlDatos.add(txtIdPlan);
        txtIdPlan.setBounds(120, 30, 295, 30);

        lblPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPaciente.setForeground(new java.awt.Color(51, 51, 51));
        lblPaciente.setText("Paciente");
        pnlDatos.add(lblPaciente);
        lblPaciente.setBounds(20, 73, 95, 20);

        cmbPaciente.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbPaciente.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccionar paciente" }));
        pnlDatos.add(cmbPaciente);
        cmbPaciente.setBounds(120, 68, 295, 30);

        lblNutriologo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNutriologo.setForeground(new java.awt.Color(51, 51, 51));
        lblNutriologo.setText("Nutriólogo");
        pnlDatos.add(lblNutriologo);
        lblNutriologo.setBounds(20, 111, 95, 20);

        cmbNutriologo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbNutriologo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccionar nutriólogo" }));
        pnlDatos.add(cmbNutriologo);
        cmbNutriologo.setBounds(120, 106, 295, 30);

        lblObjetivo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblObjetivo.setForeground(new java.awt.Color(51, 51, 51));
        lblObjetivo.setText("Objetivo");
        pnlDatos.add(lblObjetivo);
        lblObjetivo.setBounds(20, 149, 95, 20);

        cmbObjetivo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbObjetivo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Bajar de peso", "Mantener peso", "Aumentar masa muscular", "Control de glucosa" }));
        pnlDatos.add(cmbObjetivo);
        cmbObjetivo.setBounds(120, 144, 295, 30);

        lblCalorias.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCalorias.setForeground(new java.awt.Color(51, 51, 51));
        lblCalorias.setText("Kcal diarias");
        pnlDatos.add(lblCalorias);
        lblCalorias.setBounds(20, 187, 95, 20);

        txtCalorias.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCalorias);
        txtCalorias.setBounds(120, 182, 295, 30);

        lblFechaInicio.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFechaInicio.setForeground(new java.awt.Color(51, 51, 51));
        lblFechaInicio.setText("Inicio / Fin");
        pnlDatos.add(lblFechaInicio);
        lblFechaInicio.setBounds(20, 225, 95, 20);

        txtFechaInicio.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFechaInicio.setToolTipText("aaaa-mm-dd");
        pnlDatos.add(txtFechaInicio);
        txtFechaInicio.setBounds(120, 220, 140, 30);

        txtFechaFin.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtFechaFin.setToolTipText("aaaa-mm-dd");
        pnlDatos.add(txtFechaFin);
        txtFechaFin.setBounds(270, 220, 145, 30);

        pnlFondo.add(pnlDatos);
        pnlDatos.setBounds(20, 90, 440, 280);

        pnlDetalle.setBackground(new java.awt.Color(255, 255, 255));
        pnlDetalle.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Detalle del plan", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlDetalle.setLayout(null);

        lblTiempo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblTiempo.setForeground(new java.awt.Color(51, 51, 51));
        lblTiempo.setText("Tiempo de comida");
        pnlDetalle.add(lblTiempo);
        lblTiempo.setBounds(20, 35, 120, 20);

        cmbTiempoComida.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbTiempoComida.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Desayuno", "Colación matutina", "Comida", "Colación vespertina", "Cena" }));
        pnlDetalle.add(cmbTiempoComida);
        cmbTiempoComida.setBounds(20, 57, 150, 30);

        lblAlimento.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblAlimento.setForeground(new java.awt.Color(51, 51, 51));
        lblAlimento.setText("Alimento");
        pnlDetalle.add(lblAlimento);
        lblAlimento.setBounds(180, 35, 120, 20);

        cmbAlimento.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbAlimento.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Seleccionar alimento" }));
        pnlDetalle.add(cmbAlimento);
        cmbAlimento.setBounds(180, 57, 160, 30);

        lblPorcion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPorcion.setForeground(new java.awt.Color(51, 51, 51));
        lblPorcion.setText("Porción (g)");
        pnlDetalle.add(lblPorcion);
        lblPorcion.setBounds(350, 35, 120, 20);

        txtPorcion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDetalle.add(txtPorcion);
        txtPorcion.setBounds(350, 57, 70, 30);

        btnAgregarAlimento.setBackground(new java.awt.Color(69, 39, 105));
        btnAgregarAlimento.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        btnAgregarAlimento.setForeground(new java.awt.Color(255, 255, 255));
        btnAgregarAlimento.setText("+");
        btnAgregarAlimento.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnAgregarAlimento.setFocusPainted(false);
        btnAgregarAlimento.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAgregarAlimentoActionPerformed(evt);
            }
        });
        pnlDetalle.add(btnAgregarAlimento);
        btnAgregarAlimento.setBounds(428, 57, 52, 30);

        tblDetalle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblDetalle.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Tiempo", "Alimento", "Porción (g)", "Kcal"
            }
        ));
        tblDetalle.setFillsViewportHeight(true);
        tblDetalle.setRowHeight(24);
        scrDetalle.setViewportView(tblDetalle);

        pnlDetalle.add(scrDetalle);
        scrDetalle.setBounds(20, 97, 460, 130);

        btnQuitarAlimento.setBackground(new java.awt.Color(198, 40, 40));
        btnQuitarAlimento.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnQuitarAlimento.setForeground(new java.awt.Color(255, 255, 255));
        btnQuitarAlimento.setText("Quitar alimento");
        btnQuitarAlimento.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnQuitarAlimento.setFocusPainted(false);
        btnQuitarAlimento.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnQuitarAlimentoActionPerformed(evt);
            }
        });
        pnlDetalle.add(btnQuitarAlimento);
        btnQuitarAlimento.setBounds(20, 235, 150, 32);

        lblTotalKcal.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTotalKcal.setForeground(new java.awt.Color(42, 22, 66));
        lblTotalKcal.setText("Total: 0 kcal");
        lblTotalKcal.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        pnlDetalle.add(lblTotalKcal);
        lblTotalKcal.setBounds(250, 240, 230, 20);

        pnlFondo.add(pnlDetalle);
        pnlDetalle.setBounds(480, 90, 500, 280);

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
                "ID", "Paciente", "Nutriólogo", "Objetivo", "Kcal", "Inicio", "Fin"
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

    private void btnAgregarAlimentoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAgregarAlimentoActionPerformed
        agregarAlimento();
    }//GEN-LAST:event_btnAgregarAlimentoActionPerformed

    private void btnQuitarAlimentoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnQuitarAlimentoActionPerformed
        quitarAlimento();
    }//GEN-LAST:event_btnQuitarAlimentoActionPerformed

    private void btnNuevoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNuevoActionPerformed
        nuevoRegistro();
    }//GEN-LAST:event_btnNuevoActionPerformed

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        guardarPlan();
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizarPlan();
    }//GEN-LAST:event_btnActualizarActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        eliminarPlan();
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
            java.util.logging.Logger.getLogger(JF_Planes.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Planes("","").setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnActualizar;
    private javax.swing.JButton btnAgregarAlimento;
    private javax.swing.JButton btnBuscar;
    private javax.swing.JButton btnEliminar;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JButton btnNuevo;
    private javax.swing.JButton btnQuitarAlimento;
    private javax.swing.JButton btnRegresar;
    private javax.swing.JComboBox<String> cmbAlimento;
    private javax.swing.JComboBox<String> cmbNutriologo;
    private javax.swing.JComboBox<String> cmbObjetivo;
    private javax.swing.JComboBox<String> cmbPaciente;
    private javax.swing.JComboBox<String> cmbTiempoComida;
    private javax.swing.JLabel lblAlimento;
    private javax.swing.JLabel lblBuscar;
    private javax.swing.JLabel lblCalorias;
    private javax.swing.JLabel lblFechaInicio;
    private javax.swing.JLabel lblIdPlan;
    private javax.swing.JLabel lblNutriologo;
    private javax.swing.JLabel lblObjetivo;
    private javax.swing.JLabel lblPaciente;
    private javax.swing.JLabel lblPorcion;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTiempo;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JLabel lblTotalKcal;
    private javax.swing.JPanel pnlDatos;
    private javax.swing.JPanel pnlDetalle;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JScrollPane scrDetalle;
    private javax.swing.JScrollPane scrTabla;
    private javax.swing.JTable tblDetalle;
    private javax.swing.JTable tblTabla;
    private javax.swing.JTextField txtBuscar;
    private javax.swing.JTextField txtCalorias;
    private javax.swing.JTextField txtFechaFin;
    private javax.swing.JTextField txtFechaInicio;
    private javax.swing.JTextField txtIdPlan;
    private javax.swing.JTextField txtPorcion;
    // End of variables declaration//GEN-END:variables
}
