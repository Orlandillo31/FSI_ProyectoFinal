package vistas;

import conexion.Conexion2;
import java.time.LocalDate;
import javax.swing.JOptionPane;

/**
 * Reportes y estadísticas: consultas con agrupamiento/cálculos y reportes de
 * Jaspersoft con parámetros.
 */
public class JF_Reportes extends javax.swing.JFrame {

    private Conexion2 cnx;
    private String rolUsuario = "";
    private String idSesion = "";

    public JF_Reportes(String rol, String idUsuario) {
        initComponents();
        this.rolUsuario = rol;
        this.idSesion = idUsuario;

        cnx = new Conexion2();
        if (cnx.conectar("localhost", "nutrivida", "root", "") == 0) {
            JOptionPane.showMessageDialog(this, "Sin conexión a la base de datos");
            return;
        }

        if (esNutriologo()) {
            lblSubtitulo.setText("Estadísticas clínicas y resumen de tus pacientes atendidos");
        } else {
            lblSubtitulo.setText("Consultas agrupadas, cálculos generales e ingresos de la clínica");
        }

        cargarTarjetasResumen();
        ejecutarConsulta();
    }
    
    private boolean esNutriologo() {
        return rolUsuario.equalsIgnoreCase("Nutriólogo")
                || rolUsuario.equalsIgnoreCase("Nutriologo");
    }

    // Llena las 4 tarjetas superiores con COUNT, AVG y SUM del mes actual
    public void cargarTarjetasResumen() {
        LocalDate hoy = LocalDate.now();
        String inicioMes = hoy.withDayOfMonth(1).toString();
        String finMes = hoy.withDayOfMonth(hoy.lengthOfMonth()).toString();

        String filtroNutCitas = "";
        String filtroNutPacientes = "";
        String filtroNutImc = "";

        if (esNutriologo()) {
            filtroNutCitas = " AND id_nutriologo = '" + idSesion + "'";
            filtroNutPacientes = " WHERE id_paciente IN (SELECT DISTINCT id_paciente FROM citas WHERE id_nutriologo = '" + idSesion + "')";
            filtroNutImc = " WHERE id_paciente IN (SELECT DISTINCT id_paciente FROM citas WHERE id_nutriologo = '" + idSesion + "')";
        }

        // 1. Pacientes registrados (COUNT)
        String totalPacientes = cnx.obtenerDato(
                "SELECT COUNT(*) FROM pacientes" + filtroNutPacientes);
        lblValorPacientes.setText(totalPacientes.equals("") ? "0" : totalPacientes);

        // 2. Citas este mes (COUNT)
        String citasMes = cnx.obtenerDato(
                "SELECT COUNT(*) FROM citas WHERE fecha BETWEEN '" + inicioMes + "' AND '" + finMes + "'" + filtroNutCitas);
        lblValorCitasMes.setText(citasMes.equals("") ? "0" : citasMes);

        // 3. IMC promedio (AVG sobre la vista evolucion_paciente)
        String imcPromedio = cnx.obtenerDato(
                "SELECT IFNULL(ROUND(AVG(imc), 1), 0) FROM evolucion_paciente" + filtroNutImc);
        lblValorImcPromedio.setText(imcPromedio.equals("") ? "0" : imcPromedio);

        // 4. Ingresos del mes en citas completadas (SUM)
        String ingresosMes = cnx.obtenerDato(
                "SELECT IFNULL(ROUND(SUM(costo), 2), 0) FROM citas "
                + "WHERE estado = 'Completada' AND fecha BETWEEN '" + inicioMes + "' AND '" + finMes + "'" + filtroNutCitas);
        lblValorIngresos.setText("$" + (ingresosMes.equals("") ? "0" : ingresosMes));
    }

    // Ejecuta la consulta agrupada seleccionada en cmbConsulta aplicando el rango de fechas
    public void ejecutarConsulta() {
        String opcion = cmbConsulta.getSelectedItem().toString();
        String desde = txtDesde.getText().trim();
        String hasta = txtHasta.getText().trim();

        String sql = "";
        int[] anchos = {34, 22, 22, 22};

        switch (opcion) {
            case "Citas por mes":
                sql = "SELECT DATE_FORMAT(fecha, '%Y-%m') AS Mes, "
                        + "COUNT(*) AS 'Total citas', "
                        + "ROUND(AVG(costo), 2) AS 'Costo promedio ($)', "
                        + "ROUND(SUM(CASE WHEN estado = 'Completada' THEN costo ELSE 0 END), 2) AS 'Ingresos cobrados ($)' "
                        + "FROM citas WHERE 1=1 ";
                if (esNutriologo()) {
                    sql += "AND id_nutriologo = '" + idSesion + "' ";
                }
                if (!desde.equals("")) {
                    sql += "AND fecha >= '" + desde + "' ";
                }
                if (!hasta.equals("")) {
                    sql += "AND fecha <= '" + hasta + "' ";
                }
                sql += "GROUP BY DATE_FORMAT(fecha, '%Y-%m') ORDER BY Mes DESC";
                anchos = new int[]{24, 22, 27, 27};
                break;

            case "Citas por estado":
                sql = "SELECT estado AS Estado, "
                        + "COUNT(*) AS Cantidad, "
                        + "ROUND(AVG(costo), 2) AS 'Tarifa promedio ($)', "
                        + "ROUND(SUM(costo), 2) AS 'Monto total ($)' "
                        + "FROM citas WHERE 1=1 ";
                if (esNutriologo()) {
                    sql += "AND id_nutriologo = '" + idSesion + "' ";
                }
                if (!desde.equals("")) {
                    sql += "AND fecha >= '" + desde + "' ";
                }
                if (!hasta.equals("")) {
                    sql += "AND fecha <= '" + hasta + "' ";
                }
                sql += "GROUP BY estado ORDER BY Cantidad DESC";
                anchos = new int[]{28, 20, 26, 26};
                break;

            case "Pacientes por nutriólogo":
                sql = "SELECT CONCAT(u.nombre, ' ', u.apellidos) AS Nutriólogo, "
                        + "COUNT(DISTINCT c.id_paciente) AS 'Pacientes atendidos', "
                        + "COUNT(c.id_cita) AS 'Total citas', "
                        + "COUNT(DISTINCT pl.id_plan) AS 'Planes activos' "
                        + "FROM usuarios u "
                        + "LEFT JOIN citas c ON c.id_nutriologo = u.id_usuario ";
                if (!desde.equals("")) {
                    sql += "AND c.fecha >= '" + desde + "' ";
                }
                if (!hasta.equals("")) {
                    sql += "AND c.fecha <= '" + hasta + "' ";
                }
                sql += "LEFT JOIN planes_alimenticios pl ON pl.id_nutriologo = u.id_usuario "
                        + "WHERE u.id_rol = 'NUT-02' ";
                if (esNutriologo()) {
                    sql += "AND u.id_usuario = '" + idSesion + "' ";
                }
                sql += "GROUP BY u.id_usuario, u.nombre, u.apellidos ORDER BY `Pacientes atendidos` DESC";
                anchos = new int[]{36, 22, 20, 22};
                break;

            case "Promedio de IMC por paciente":
                sql = "SELECT paciente AS Paciente, "
                        + "COUNT(*) AS Consultas, "
                        + "ROUND(AVG(peso_kg), 1) AS 'Peso prom. (kg)', "
                        + "ROUND(AVG(imc), 1) AS 'IMC promedio' "
                        + "FROM evolucion_paciente WHERE 1=1 ";
                if (esNutriologo()) {
                    sql += "AND id_paciente IN (SELECT DISTINCT id_paciente FROM citas WHERE id_nutriologo = '" + idSesion + "') ";
                }
                if (!desde.equals("")) {
                    sql += "AND fecha >= '" + desde + "' ";
                }
                if (!hasta.equals("")) {
                    sql += "AND fecha <= '" + hasta + "' ";
                }
                sql += "GROUP BY id_paciente, paciente ORDER BY `IMC promedio` DESC";
                anchos = new int[]{38, 18, 22, 22};
                break;

            case "Alimentos por categoría":
                sql = "SELECT ca.nombre AS Categoría, "
                        + "COUNT(a.id_alimento) AS 'Alimentos catálogo', "
                        + "ROUND(AVG(a.calorias), 1) AS 'Kcal promedio', "
                        + "IFNULL(ROUND(SUM(dp.porcion_g), 0), 0) AS 'Gramos recetados' "
                        + "FROM categorias_alimento ca "
                        + "LEFT JOIN alimentos a ON a.id_categoria = ca.id_categoria "
                        + "LEFT JOIN detalle_plan dp ON dp.id_alimento = a.id_alimento "
                        + "LEFT JOIN planes_alimenticios pl ON pl.id_plan = dp.id_plan ";
                if (!desde.equals("")) {
                    sql += "AND pl.fecha_inicio >= '" + desde + "' ";
                }
                if (!hasta.equals("")) {
                    sql += "AND pl.fecha_inicio <= '" + hasta + "' ";
                }
                if (esNutriologo()) {
                    sql += "AND pl.id_nutriologo = '" + idSesion + "' ";
                }
                sql += "GROUP BY ca.id_categoria, ca.nombre ORDER BY `Alimentos catálogo` DESC";
                anchos = new int[]{34, 22, 22, 22};
                break;

            case "Ingresos por nutriólogo":
                sql = "SELECT CONCAT(u.nombre, ' ', u.apellidos) AS Nutriólogo, "
                        + "COUNT(c.id_cita) AS 'Citas completadas', "
                        + "IFNULL(ROUND(AVG(c.costo), 2), 0) AS 'Ticket promedio ($)', "
                        + "IFNULL(ROUND(SUM(c.costo), 2), 0) AS 'Total generado ($)' "
                        + "FROM usuarios u "
                        + "LEFT JOIN citas c ON c.id_nutriologo = u.id_usuario AND c.estado = 'Completada' ";
                if (!desde.equals("")) {
                    sql += "AND c.fecha >= '" + desde + "' ";
                }
                if (!hasta.equals("")) {
                    sql += "AND c.fecha <= '" + hasta + "' ";
                }
                sql += "WHERE u.id_rol = 'NUT-02' ";
                if (esNutriologo()) {
                    sql += "AND u.id_usuario = '" + idSesion + "' ";
                }
                sql += "GROUP BY u.id_usuario, u.nombre, u.apellidos ORDER BY `Total generado ($)` DESC";
                anchos = new int[]{36, 20, 22, 22};
                break;
        }

        cnx.entablar(sql, tblResultados, anchos[0], anchos[1], anchos[2], anchos[3]);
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
        pnlCardPacientes = new javax.swing.JPanel();
        lblCardPacientes = new javax.swing.JLabel();
        lblValorPacientes = new javax.swing.JLabel();
        pnlCardCitasMes = new javax.swing.JPanel();
        lblCardCitasMes = new javax.swing.JLabel();
        lblValorCitasMes = new javax.swing.JLabel();
        pnlCardImcPromedio = new javax.swing.JPanel();
        lblCardImcPromedio = new javax.swing.JLabel();
        lblValorImcPromedio = new javax.swing.JLabel();
        pnlCardIngresos = new javax.swing.JPanel();
        lblCardIngresos = new javax.swing.JLabel();
        lblValorIngresos = new javax.swing.JLabel();
        pnlEstadisticas = new javax.swing.JPanel();
        lblConsulta = new javax.swing.JLabel();
        cmbConsulta = new javax.swing.JComboBox<>();
        btnConsultar = new javax.swing.JButton();
        lblDesde = new javax.swing.JLabel();
        txtDesde = new javax.swing.JTextField();
        lblHasta = new javax.swing.JLabel();
        txtHasta = new javax.swing.JTextField();
        scrResultados = new javax.swing.JScrollPane();
        tblResultados = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("NutriVida - Reportes y estadísticas");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(1000, 660));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("Reportes y estadísticas");
        pnlEncabezado.add(lblTitulo);
        lblTitulo.setBounds(25, 10, 650, 35);

        lblSubtitulo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitulo.setForeground(new java.awt.Color(206, 190, 227));
        lblSubtitulo.setText("Consultas agrupadas, cálculos y reportes de Jaspersoft");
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

        pnlCardPacientes.setBackground(new java.awt.Color(255, 255, 255));
        pnlCardPacientes.setLayout(null);

        lblCardPacientes.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCardPacientes.setForeground(new java.awt.Color(117, 117, 117));
        lblCardPacientes.setText("Pacientes registrados");
        pnlCardPacientes.add(lblCardPacientes);
        lblCardPacientes.setBounds(15, 10, 200, 20);

        lblValorPacientes.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        lblValorPacientes.setForeground(new java.awt.Color(42, 22, 66));
        lblValorPacientes.setText("0");
        pnlCardPacientes.add(lblValorPacientes);
        lblValorPacientes.setBounds(15, 33, 200, 40);

        pnlFondo.add(pnlCardPacientes);
        pnlCardPacientes.setBounds(20, 90, 225, 85);

        pnlCardCitasMes.setBackground(new java.awt.Color(255, 255, 255));
        pnlCardCitasMes.setLayout(null);

        lblCardCitasMes.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCardCitasMes.setForeground(new java.awt.Color(117, 117, 117));
        lblCardCitasMes.setText("Citas este mes");
        pnlCardCitasMes.add(lblCardCitasMes);
        lblCardCitasMes.setBounds(15, 10, 200, 20);

        lblValorCitasMes.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        lblValorCitasMes.setForeground(new java.awt.Color(25, 118, 210));
        lblValorCitasMes.setText("0");
        pnlCardCitasMes.add(lblValorCitasMes);
        lblValorCitasMes.setBounds(15, 33, 200, 40);

        pnlFondo.add(pnlCardCitasMes);
        pnlCardCitasMes.setBounds(265, 90, 225, 85);

        pnlCardImcPromedio.setBackground(new java.awt.Color(255, 255, 255));
        pnlCardImcPromedio.setLayout(null);

        lblCardImcPromedio.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCardImcPromedio.setForeground(new java.awt.Color(117, 117, 117));
        lblCardImcPromedio.setText("IMC promedio");
        pnlCardImcPromedio.add(lblCardImcPromedio);
        lblCardImcPromedio.setBounds(15, 10, 200, 20);

        lblValorImcPromedio.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        lblValorImcPromedio.setForeground(new java.awt.Color(104, 159, 56));
        lblValorImcPromedio.setText("0");
        pnlCardImcPromedio.add(lblValorImcPromedio);
        lblValorImcPromedio.setBounds(15, 33, 200, 40);

        pnlFondo.add(pnlCardImcPromedio);
        pnlCardImcPromedio.setBounds(510, 90, 225, 85);

        pnlCardIngresos.setBackground(new java.awt.Color(255, 255, 255));
        pnlCardIngresos.setLayout(null);

        lblCardIngresos.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCardIngresos.setForeground(new java.awt.Color(117, 117, 117));
        lblCardIngresos.setText("Ingresos del mes ($)");
        pnlCardIngresos.add(lblCardIngresos);
        lblCardIngresos.setBounds(15, 10, 200, 20);

        lblValorIngresos.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        lblValorIngresos.setForeground(new java.awt.Color(69, 39, 105));
        lblValorIngresos.setText("0");
        pnlCardIngresos.add(lblValorIngresos);
        lblValorIngresos.setBounds(15, 33, 200, 40);

        pnlFondo.add(pnlCardIngresos);
        pnlCardIngresos.setBounds(755, 90, 225, 85);

        pnlEstadisticas.setBackground(new java.awt.Color(255, 255, 255));
        pnlEstadisticas.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Estadísticas", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlEstadisticas.setLayout(null);

        lblConsulta.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblConsulta.setForeground(new java.awt.Color(51, 51, 51));
        lblConsulta.setText("Consulta");
        pnlEstadisticas.add(lblConsulta);
        lblConsulta.setBounds(20, 35, 80, 20);

        cmbConsulta.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbConsulta.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Citas por mes", "Citas por estado", "Pacientes por nutriólogo", "Promedio de IMC por paciente", "Alimentos por categoría", "Ingresos por nutriólogo" }));
        pnlEstadisticas.add(cmbConsulta);
        cmbConsulta.setBounds(100, 30, 210, 30);

        btnConsultar.setBackground(new java.awt.Color(69, 39, 105));
        btnConsultar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnConsultar.setForeground(new java.awt.Color(255, 255, 255));
        btnConsultar.setText("Consultar");
        btnConsultar.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        btnConsultar.setFocusPainted(false);
        btnConsultar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnConsultarActionPerformed(evt);
            }
        });
        pnlEstadisticas.add(btnConsultar);
        btnConsultar.setBounds(770, 30, 155, 34);

        lblDesde.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblDesde.setForeground(new java.awt.Color(51, 51, 51));
        lblDesde.setText("Desde");
        pnlEstadisticas.add(lblDesde);
        lblDesde.setBounds(320, 30, 80, 20);

        txtDesde.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtDesde.setToolTipText("aaaa-mm-dd");
        pnlEstadisticas.add(txtDesde);
        txtDesde.setBounds(400, 30, 140, 30);

        lblHasta.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHasta.setForeground(new java.awt.Color(51, 51, 51));
        lblHasta.setText("Hasta");
        pnlEstadisticas.add(lblHasta);
        lblHasta.setBounds(560, 30, 50, 20);

        txtHasta.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtHasta.setToolTipText("aaaa-mm-dd");
        pnlEstadisticas.add(txtHasta);
        txtHasta.setBounds(610, 30, 140, 30);

        tblResultados.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblResultados.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Concepto", "Cantidad", "Promedio", "Total"
            }
        ));
        tblResultados.setFillsViewportHeight(true);
        tblResultados.setRowHeight(24);
        scrResultados.setViewportView(tblResultados);

        pnlEstadisticas.add(scrResultados);
        scrResultados.setBounds(20, 80, 920, 350);

        pnlFondo.add(pnlEstadisticas);
        pnlEstadisticas.setBounds(20, 190, 960, 450);

        getContentPane().add(pnlFondo, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnRegresarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegresarActionPerformed
        this.dispose();
    }//GEN-LAST:event_btnRegresarActionPerformed

    private void btnConsultarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnConsultarActionPerformed
        ejecutarConsulta();
    }//GEN-LAST:event_btnConsultarActionPerformed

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
            java.util.logging.Logger.getLogger(JF_Reportes.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Reportes("","").setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnConsultar;
    private javax.swing.JButton btnRegresar;
    private javax.swing.JComboBox<String> cmbConsulta;
    private javax.swing.JLabel lblCardCitasMes;
    private javax.swing.JLabel lblCardImcPromedio;
    private javax.swing.JLabel lblCardIngresos;
    private javax.swing.JLabel lblCardPacientes;
    private javax.swing.JLabel lblConsulta;
    private javax.swing.JLabel lblDesde;
    private javax.swing.JLabel lblHasta;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JLabel lblValorCitasMes;
    private javax.swing.JLabel lblValorImcPromedio;
    private javax.swing.JLabel lblValorIngresos;
    private javax.swing.JLabel lblValorPacientes;
    private javax.swing.JPanel pnlCardCitasMes;
    private javax.swing.JPanel pnlCardImcPromedio;
    private javax.swing.JPanel pnlCardIngresos;
    private javax.swing.JPanel pnlCardPacientes;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlEstadisticas;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JScrollPane scrResultados;
    private javax.swing.JTable tblResultados;
    private javax.swing.JTextField txtDesde;
    private javax.swing.JTextField txtHasta;
    // End of variables declaration//GEN-END:variables
}
