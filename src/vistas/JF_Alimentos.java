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
 * Catálogo de alimentos con imagen e información nutricional (consultar,
 * insertar, actualizar y eliminar).
 */
public class JF_Alimentos extends javax.swing.JFrame {

    /**
     * Archivo de imagen seleccionado (para guardarlo en la columna BLOB de la
     * BD).
     */
    private java.io.File archivoImagen;
    private Conexion2 cnx;
    private boolean fotoQuitada = false;
    private String numeroConsecutivo = "001";

    /**
     * Creates new form FrmAlimentos
     */
    public JF_Alimentos() {
        initComponents();
        cnx = new Conexion2();
        if (cnx.conectar("localhost", "nutrivida", "root", "") == 0) {
            JOptionPane.showMessageDialog(this, "Sin conexión a la base de datos");
        }
        cargarTabla("");
        nuevoRegistro();
    }

    // Consulta a la BD qué número consecutivo sigue (ej. "021")
    public void calcularConsecutivo() {
        String maxStr = cnx.obtenerDato("SELECT IFNULL(MAX(CAST(SUBSTRING(id_alimento, 5) AS UNSIGNED)), 0) FROM alimentos");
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

    // Arma el ID en vivo con las 3 primeras letras del nombre (ej. MAN-060)
    public void actualizarIdEnVivo() {
        if (tblTabla.getSelectedRow() != -1) {
            return;
        }

        String nom = txtNombre.getText().trim().toUpperCase();
        String prefijo = "ALI";
        if (nom.length() >= 3) {
            prefijo = nom.substring(0, 3);
        }

        txtIdAlimento.setText(prefijo + "-" + numeroConsecutivo);
    }

    // Convierte el texto del combo (ej. "Grasas") a su código real (ej. "GRA-08")
    public String obtenerIdCategoria() {
        String cat = cmbCategoria.getSelectedItem().toString();
        String idCat = cnx.obtenerDato("SELECT id_categoria FROM categorias_alimentos WHERE nombre = '" + cat + "'");
        if (idCat.equals("")) {
            idCat = cnx.obtenerDato("SELECT id_categoria FROM categorias WHERE nombre = '" + cat + "'");
        }
        return idCat;
    }

    // Llena la tabla con los datos nutricionales
    public void cargarTabla(String buscar) {
        String sql = "SELECT id_alimento AS ID, nombre AS Nombre, id_categoria AS Categoría, "
                + "porcion_g AS `Porción (g)`, calorias AS Kcal, "
                + "proteinas_g AS Proteínas, carbohidratos_g AS `Carbohid.`, grasas_g AS Grasas "
                + "FROM alimentos ";

        if (!buscar.equals("")) {
            sql = sql + "WHERE nombre LIKE '%" + buscar + "%' "
                    + "OR id_categoria LIKE '%" + buscar + "%' ";
        }

        sql = sql + "ORDER BY id_alimento";
        cnx.entablar(sql, tblTabla, 11, 23, 15, 11, 10, 10, 10, 10);
    }

    // Al dar clic en una fila, carga todos los campos y la imagen del alimento
    public void seleccionarFila() {
        int fila = tblTabla.getSelectedRow();
        if (fila == -1) {
            return;
        }

        String id = tblTabla.getValueAt(fila, 0).toString();
        String sql = "SELECT * FROM alimentos WHERE id_alimento = ?";

        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                txtIdAlimento.setText(rs.getString("id_alimento"));
                txtNombre.setText(rs.getString("nombre"));
                String idCat = rs.getString("id_categoria");
                String nomCat = cnx.obtenerDato("SELECT nombre FROM categorias_alimentos WHERE id_categoria = '" + idCat + "'");
                if (nomCat.equals("")) {
                    nomCat = cnx.obtenerDato("SELECT nombre FROM categorias WHERE id_categoria = '" + idCat + "'");
                }
                if (!nomCat.equals("")) {
                    cmbCategoria.setSelectedItem(nomCat);
                }
                txtPorcion.setText(rs.getString("porcion_g"));
                txtUnidad.setText(rs.getString("unidad"));
                txtCalorias.setText(rs.getString("calorias"));
                txtProteinas.setText(rs.getString("proteinas_g"));
                txtCarbohidratos.setText(rs.getString("carbohidratos_g"));
                txtGrasas.setText(rs.getString("grasas_g"));
                txtFibra.setText(rs.getString("fibra_g"));

                archivoImagen = null;
                fotoQuitada = false;
                byte[] fotoBytes = rs.getBytes("imagen");
                if (fotoBytes != null) {
                    ImageIcon icono = new ImageIcon(fotoBytes);
                    Image img = icono.getImage().getScaledInstance(lblFoto.getWidth(), lblFoto.getHeight(), Image.SCALE_SMOOTH);
                    lblFoto.setText("");
                    lblFoto.setIcon(new ImageIcon(img));
                } else {
                    lblFoto.setIcon(null);
                    lblFoto.setText("Sin imagen");
                }
            }
            rs.close();
            ps.close();
            cn.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar alimento: " + e.getMessage());
        }
    }

    // Prepara el formulario para un alimento nuevo
    public void nuevoRegistro() {
        limpiarCampos();
        calcularConsecutivo();
        actualizarIdEnVivo();
        txtNombre.requestFocus();
    }

    // Limpia todas las cajas de texto y la imagen
    public void limpiarCampos() {
        txtIdAlimento.setText("");
        txtNombre.setText("");
        cmbCategoria.setSelectedIndex(0);
        txtPorcion.setText("");
        txtUnidad.setText("");
        txtCalorias.setText("");
        txtProteinas.setText("");
        txtCarbohidratos.setText("");
        txtGrasas.setText("");
        txtFibra.setText("");
        quitarImagen();
        fotoQuitada = false;
        tblTabla.clearSelection();
    }

    // Revisa que los datos obligatorios estén llenos
    public boolean validarCampos() {
        if (txtNombre.getText().trim().equals("")
                || txtPorcion.getText().trim().equals("")
                || txtCalorias.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Por favor llena al menos Nombre, Porción (g) y Calorías.");
            return false;
        }
        return true;
    }

    // Inserta un nuevo alimento en la base de datos
    public void guardarAlimento() {
        if (!validarCampos()) {
            return;
        }

        String id = txtIdAlimento.getText().trim();
        String nombre = txtNombre.getText().trim();
        String categoria = obtenerIdCategoria();
        String unidad = txtUnidad.getText().trim();

        String sql = "INSERT INTO alimentos (id_alimento, nombre, id_categoria, porcion_g, unidad, "
                + "calorias, proteinas_g, carbohidratos_g, grasas_g, fibra_g, imagen) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try {
            double porcion = Double.parseDouble(txtPorcion.getText().trim());
            double calorias = Double.parseDouble(txtCalorias.getText().trim());
            double proteinas = txtProteinas.getText().trim().equals("") ? 0 : Double.parseDouble(txtProteinas.getText().trim());
            double carbohidratos = txtCarbohidratos.getText().trim().equals("") ? 0 : Double.parseDouble(txtCarbohidratos.getText().trim());
            double grasas = txtGrasas.getText().trim().equals("") ? 0 : Double.parseDouble(txtGrasas.getText().trim());
            double fibra = txtFibra.getText().trim().equals("") ? 0 : Double.parseDouble(txtFibra.getText().trim());

            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);

            ps.setString(1, id);
            ps.setString(2, nombre);
            ps.setString(3, categoria);
            ps.setDouble(4, porcion);
            ps.setString(5, unidad.equals("") ? "1 porción" : unidad);
            ps.setDouble(6, calorias);
            ps.setDouble(7, proteinas);
            ps.setDouble(8, carbohidratos);
            ps.setDouble(9, grasas);
            ps.setDouble(10, fibra);

            if (archivoImagen != null) {
                FileInputStream fis = new FileInputStream(archivoImagen);
                ps.setBinaryStream(11, fis, (int) archivoImagen.length());
            } else {
                ps.setNull(11, java.sql.Types.LONGVARBINARY);
            }

            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Alimento guardado correctamente con ID: " + id);
            cargarTabla("");
            nuevoRegistro();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Porción, calorías y nutrientes deben ser valores numéricos.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al guardar alimento: " + e.getMessage());
        }
    }

    // Actualiza el alimento seleccionado
    public void actualizarAlimento() {
        String id = txtIdAlimento.getText().trim();
        if (id.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un alimento de la tabla.");
            return;
        }
        if (!validarCampos()) {
            return;
        }

        String nombre = txtNombre.getText().trim();
        String categoria = obtenerIdCategoria();
        String unidad = txtUnidad.getText().trim();

        String sql;
        if (archivoImagen != null || fotoQuitada) {
            sql = "UPDATE alimentos SET nombre=?, id_categoria=?, porcion_g=?, unidad=?, "
                    + "calorias=?, proteinas_g=?, carbohidratos_g=?, grasas_g=?, fibra_g=?, imagen=? "
                    + "WHERE id_alimento=?";
        } else {
            sql = "UPDATE alimentos SET nombre=?, id_categoria=?, porcion_g=?, unidad=?, "
                    + "calorias=?, proteinas_g=?, carbohidratos_g=?, grasas_g=?, fibra_g=? "
                    + "WHERE id_alimento=?";
        }

        try {
            double porcion = Double.parseDouble(txtPorcion.getText().trim());
            double calorias = Double.parseDouble(txtCalorias.getText().trim());
            double proteinas = txtProteinas.getText().trim().equals("") ? 0 : Double.parseDouble(txtProteinas.getText().trim());
            double carbohidratos = txtCarbohidratos.getText().trim().equals("") ? 0 : Double.parseDouble(txtCarbohidratos.getText().trim());
            double grasas = txtGrasas.getText().trim().equals("") ? 0 : Double.parseDouble(txtGrasas.getText().trim());
            double fibra = txtFibra.getText().trim().equals("") ? 0 : Double.parseDouble(txtFibra.getText().trim());

            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);

            ps.setString(1, nombre);
            ps.setString(2, categoria);
            ps.setDouble(3, porcion);
            ps.setString(4, unidad.equals("") ? "1 porción" : unidad);
            ps.setDouble(5, calorias);
            ps.setDouble(6, proteinas);
            ps.setDouble(7, carbohidratos);
            ps.setDouble(8, grasas);
            ps.setDouble(9, fibra);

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

            JOptionPane.showMessageDialog(this, "Alimento actualizado correctamente.");
            cargarTabla("");
            nuevoRegistro();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Porción, calorías y nutrientes deben ser valores numéricos.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al actualizar alimento: " + e.getMessage());
        }
    }

    // Elimina el alimento seleccionado
    public void eliminarAlimento() {
        String id = txtIdAlimento.getText().trim();
        if (id.equals("")) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un alimento de la tabla.");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this, "¿Seguro que deseas eliminar el alimento " + id + "?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM alimentos WHERE id_alimento = ?";
        try {
            Connection cn = conectarBD();
            PreparedStatement ps = cn.prepareStatement(sql);
            ps.setString(1, id);
            ps.executeUpdate();
            ps.close();
            cn.close();

            JOptionPane.showMessageDialog(this, "Alimento eliminado correctamente.");
            cargarTabla("");
            nuevoRegistro();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se puede eliminar este alimento porque está incluido en algún plan nutricional.");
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
        lblIdAlimento = new javax.swing.JLabel();
        txtIdAlimento = new javax.swing.JTextField();
        lblNombre = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        lblCategoria = new javax.swing.JLabel();
        cmbCategoria = new javax.swing.JComboBox<>();
        lblPorcion = new javax.swing.JLabel();
        txtPorcion = new javax.swing.JTextField();
        lblUnidad = new javax.swing.JLabel();
        txtUnidad = new javax.swing.JTextField();
        lblCalorias = new javax.swing.JLabel();
        txtCalorias = new javax.swing.JTextField();
        lblProteinas = new javax.swing.JLabel();
        txtProteinas = new javax.swing.JTextField();
        lblCarbohidratos = new javax.swing.JLabel();
        txtCarbohidratos = new javax.swing.JTextField();
        lblGrasas = new javax.swing.JLabel();
        txtGrasas = new javax.swing.JTextField();
        lblFibra = new javax.swing.JLabel();
        txtFibra = new javax.swing.JTextField();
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
        setTitle("NutriVida - Catálogo de alimentos");
        setResizable(false);

        pnlFondo.setBackground(new java.awt.Color(231, 225, 238));
        pnlFondo.setPreferredSize(new java.awt.Dimension(1000, 660));
        pnlFondo.setLayout(null);

        pnlEncabezado.setBackground(new java.awt.Color(69, 39, 105));
        pnlEncabezado.setLayout(null);

        lblTitulo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(255, 255, 255));
        lblTitulo.setText("Catálogo de alimentos");
        pnlEncabezado.add(lblTitulo);
        lblTitulo.setBounds(25, 10, 650, 35);

        lblSubtitulo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblSubtitulo.setForeground(new java.awt.Color(206, 190, 227));
        lblSubtitulo.setText("Alimentos con su información nutricional por porción");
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
        pnlDatos.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Información del alimento", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlDatos.setLayout(null);

        lblIdAlimento.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblIdAlimento.setForeground(new java.awt.Color(51, 51, 51));
        lblIdAlimento.setText("ID alimento");
        pnlDatos.add(lblIdAlimento);
        lblIdAlimento.setBounds(20, 40, 105, 20);

        txtIdAlimento.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtIdAlimento.setEditable(false);
        txtIdAlimento.setBackground(new java.awt.Color(238, 238, 238));
        txtIdAlimento.setToolTipText("Se genera automáticamente");
        pnlDatos.add(txtIdAlimento);
        txtIdAlimento.setBounds(130, 35, 200, 30);

        lblNombre.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblNombre.setForeground(new java.awt.Color(51, 51, 51));
        lblNombre.setText("Nombre");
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

        lblCategoria.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCategoria.setForeground(new java.awt.Color(51, 51, 51));
        lblCategoria.setText("Categoría");
        pnlDatos.add(lblCategoria);
        lblCategoria.setBounds(20, 120, 105, 20);

        cmbCategoria.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cmbCategoria.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Frutas", "Verduras", "Cereales", "Leguminosas", "Origen animal", "Lácteos", "Grasas", "Azúcares", "Bebidas" }));
        pnlDatos.add(cmbCategoria);
        cmbCategoria.setBounds(130, 115, 200, 30);

        lblPorcion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPorcion.setForeground(new java.awt.Color(51, 51, 51));
        lblPorcion.setText("Porción (g)");
        pnlDatos.add(lblPorcion);
        lblPorcion.setBounds(20, 160, 105, 20);

        txtPorcion.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtPorcion);
        txtPorcion.setBounds(130, 155, 200, 30);

        lblUnidad.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblUnidad.setForeground(new java.awt.Color(51, 51, 51));
        lblUnidad.setText("Unidad");
        pnlDatos.add(lblUnidad);
        lblUnidad.setBounds(20, 200, 105, 20);

        txtUnidad.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtUnidad.setToolTipText("Ej. 1 pieza, 1 taza");
        pnlDatos.add(txtUnidad);
        txtUnidad.setBounds(130, 195, 200, 30);

        lblCalorias.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCalorias.setForeground(new java.awt.Color(51, 51, 51));
        lblCalorias.setText("Calorías");
        pnlDatos.add(lblCalorias);
        lblCalorias.setBounds(360, 40, 100, 20);

        txtCalorias.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCalorias);
        txtCalorias.setBounds(465, 35, 210, 30);

        lblProteinas.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblProteinas.setForeground(new java.awt.Color(51, 51, 51));
        lblProteinas.setText("Proteínas (g)");
        pnlDatos.add(lblProteinas);
        lblProteinas.setBounds(360, 80, 100, 20);

        txtProteinas.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtProteinas);
        txtProteinas.setBounds(465, 75, 210, 30);

        lblCarbohidratos.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCarbohidratos.setForeground(new java.awt.Color(51, 51, 51));
        lblCarbohidratos.setText("Carbohid. (g)");
        pnlDatos.add(lblCarbohidratos);
        lblCarbohidratos.setBounds(360, 120, 100, 20);

        txtCarbohidratos.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtCarbohidratos);
        txtCarbohidratos.setBounds(465, 115, 210, 30);

        lblGrasas.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblGrasas.setForeground(new java.awt.Color(51, 51, 51));
        lblGrasas.setText("Grasas (g)");
        pnlDatos.add(lblGrasas);
        lblGrasas.setBounds(360, 160, 100, 20);

        txtGrasas.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtGrasas);
        txtGrasas.setBounds(465, 155, 210, 30);

        lblFibra.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblFibra.setForeground(new java.awt.Color(51, 51, 51));
        lblFibra.setText("Fibra (g)");
        pnlDatos.add(lblFibra);
        lblFibra.setBounds(360, 200, 100, 20);

        txtFibra.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        pnlDatos.add(txtFibra);
        txtFibra.setBounds(465, 195, 210, 30);

        pnlFondo.add(pnlDatos);
        pnlDatos.setBounds(20, 90, 700, 280);

        pnlFoto.setBackground(new java.awt.Color(255, 255, 255));
        pnlFoto.setBorder(javax.swing.BorderFactory.createTitledBorder(null, "Imagen", javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION, javax.swing.border.TitledBorder.DEFAULT_POSITION, new java.awt.Font("Segoe UI", 1, 14), new java.awt.Color(69, 39, 105))); // NOI18N
        pnlFoto.setLayout(null);

        lblFoto.setFont(new java.awt.Font("Segoe UI", 2, 13)); // NOI18N
        lblFoto.setForeground(new java.awt.Color(117, 117, 117));
        lblFoto.setText("Sin imagen");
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
        txtBuscar.setToolTipText("Nombre del alimento");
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
                "ID", "Nombre", "Categoría", "Porción (g)", "Kcal", "Proteínas", "Carbohid.", "Grasas"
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
        guardarAlimento();
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnActualizarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActualizarActionPerformed
        actualizarAlimento();
    }//GEN-LAST:event_btnActualizarActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        eliminarAlimento();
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
        lblFoto.setText("Sin imagen");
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
            java.util.logging.Logger.getLogger(JF_Alimentos.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new JF_Alimentos().setVisible(true);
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
    private javax.swing.JComboBox<String> cmbCategoria;
    private javax.swing.JLabel lblBuscar;
    private javax.swing.JLabel lblCalorias;
    private javax.swing.JLabel lblCarbohidratos;
    private javax.swing.JLabel lblCategoria;
    private javax.swing.JLabel lblFibra;
    private javax.swing.JLabel lblFoto;
    private javax.swing.JLabel lblGrasas;
    private javax.swing.JLabel lblIdAlimento;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblPorcion;
    private javax.swing.JLabel lblProteinas;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JLabel lblUnidad;
    private javax.swing.JPanel pnlDatos;
    private javax.swing.JPanel pnlEncabezado;
    private javax.swing.JPanel pnlFondo;
    private javax.swing.JPanel pnlFoto;
    private javax.swing.JScrollPane scrTabla;
    private javax.swing.JTable tblTabla;
    private javax.swing.JTextField txtBuscar;
    private javax.swing.JTextField txtCalorias;
    private javax.swing.JTextField txtCarbohidratos;
    private javax.swing.JTextField txtFibra;
    private javax.swing.JTextField txtGrasas;
    private javax.swing.JTextField txtIdAlimento;
    private javax.swing.JTextField txtNombre;
    private javax.swing.JTextField txtPorcion;
    private javax.swing.JTextField txtProteinas;
    private javax.swing.JTextField txtUnidad;
    // End of variables declaration//GEN-END:variables
}
