package controlador;

import vista.ventana;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

// NUEVAS IMPORTACIONES PARA MIGRACIÓN MAVEN
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.UIManager;
import modelo.JSONHandler;

/**
 * Controlador principal que implementa todas las funcionalidades de concurrencia
 * y las nuevas características de la migración a Maven.
 */
public class ControladorNuevo {

    private ventana vista;
    private List<modelo.persona> contactos = new ArrayList<>();
    private javax.swing.Timer busquedaTimer;
    
    private final Object exportLock = new Object();
    private final Object contactosLock = new Object();
    private final Map<String, ReentrantLock> locksContactos = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    
    private int contactoSeleccionadoIndex = -1;
    private static final Logger logger = Logger.getLogger(ControladorNuevo.class.getName());
    private final long TIMEOUT_EDICION = 5000;

    public ControladorNuevo(ventana vista) {
        this.vista = vista;
        configurarLogger();
    }

    private void configurarLogger() {
        logger.setLevel(Level.INFO);
    }

    /**
     * NUEVO MÉTODO: Configura FlatLaf para interfaz moderna
     */
    private void configurarAparienciaModerno() {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
            SwingUtilities.updateComponentTreeUI(vista);
            logger.info("FlatLaf configurado exitosamente - Interfaz moderna activada");
        } catch (Exception ex) {
            logger.warning("No se pudo configurar FlatLaf: " + ex.getMessage());
            try {
                UIManager.setLookAndFeel(UIManager.getLookAndFeel());
                SwingUtilities.updateComponentTreeUI(vista);
            } catch (Exception e) {
                logger.severe("Error al configurar look and feel: " + e.getMessage());
            }
        }
    }

    /**
     * Inicializa todos los componentes del controlador
     */
    public void inicializar() {
        logger.info("Inicializando controlador con soporte de concurrencia y Maven");
        
        // NUEVO: Configurar apariencia moderna con FlatLaf
        configurarAparienciaModerno();
        
        // NUEVO: Verificar botones JSON
        verificarBotonesJSON();
        
        // Cargar contactos existentes al iniciar
        cargarContactosExistentes();
        
        // Atajos de teclado
        configurarAtajosTeclado();
        
        // Eventos de botones
        configurarEventosBotones();

        // REQUISITO: Configurar búsqueda con timer para ejecución en segundo plano
        configurarBusqueda();
        
        // Menú contextual
        inicializarMenuContextual();
        
        // Configurar combo box de filtrado
        vista.cmbFiltrarCat.addActionListener(e -> filtrarCategoria());
        
        // Inicialmente ocultar el botón Confirmar
        if (vista.btn_confirmar != null) {
            vista.btn_confirmar.setVisible(false);
        }
        
        logger.info("Controlador inicializado exitosamente con todas las funcionalidades Maven");
    }

    /**
     * NUEVO MÉTODO: Verificar que los botones JSON están configurados
     */
    private void verificarBotonesJSON() {
        if (vista.btnExportarJSON == null) {
            logger.warning("btnExportarJSON no está inicializado en la vista");
        } else {
            logger.info("btnExportarJSON está listo para usar");
        }
        
        if (vista.btnImportarJSON == null) {
            logger.warning("btnImportarJSON no está inicializado en la vista");
        } else {
            logger.info("btnImportarJSON está listo para usar");
        }
    }

    private void configurarAtajosTeclado() {
        InputMap im = vista.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = vista.getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_1, KeyEvent.CTRL_DOWN_MASK), "tab1");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_2, KeyEvent.CTRL_DOWN_MASK), "tab2");
        // NUEVO: Atajo para JSON
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_J, KeyEvent.CTRL_DOWN_MASK), "exportJSON");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_I, KeyEvent.CTRL_DOWN_MASK), "importJSON");
        
        am.put("tab1", new AbstractAction() { 
            public void actionPerformed(ActionEvent e) { 
                vista.tabbedPane.setSelectedIndex(0); 
            }
        });
        am.put("tab2", new AbstractAction() { 
            public void actionPerformed(ActionEvent e) { 
                vista.tabbedPane.setSelectedIndex(1); 
            }
        });
        am.put("exportJSON", new AbstractAction() { 
            public void actionPerformed(ActionEvent e) { 
                exportarJSON(); 
            }
        });
        am.put("importJSON", new AbstractAction() { 
            public void actionPerformed(ActionEvent e) { 
                importarJSON(); 
            }
        });
    }

    private void configurarEventosBotones() {
        vista.btn_add.addActionListener(e -> agregarContacto());
        vista.btn_modificar.addActionListener(e -> iniciarModificacionContacto());
        vista.btn_eliminar.addActionListener(e -> eliminarContacto());
        vista.btnImportar.addActionListener(e -> importarContactos());
        vista.btnExportar.addActionListener(e -> exportarCSV());
        
        // NUEVO: Conectar botones JSON
        if (vista.btnExportarJSON != null) {
            vista.btnExportarJSON.addActionListener(e -> exportarJSON());
            logger.info("Botón Exportar JSON conectado");
        } else {
            logger.warning("No se pudo conectar btnExportarJSON - botón no encontrado");
        }
        
        if (vista.btnImportarJSON != null) {
            vista.btnImportarJSON.addActionListener(e -> importarJSON());
            logger.info("Botón Importar JSON conectado");
        } else {
            logger.warning("No se pudo conectar btnImportarJSON - botón no encontrado");
        }
        
        // Evento para el botón Confirmar
        if (vista.btn_confirmar != null) {
            vista.btn_confirmar.addActionListener(e -> modificarContacto());
        }
    }

    /**
     * NUEVO MÉTODO CORREGIDO: Exporta contactos a formato JSON
     */
    public void exportarJSON() {
        logger.info("Iniciando proceso de exportación JSON...");
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Exportar contactos a JSON");
        fileChooser.setSelectedFile(new File("contactos_exportados.json"));
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Archivos JSON", "json"));
        
        int resultado = fileChooser.showSaveDialog(vista);
        if (resultado == JFileChooser.APPROVE_OPTION) {
            // CORRECCIÓN: No usar 'final' aquí porque necesitamos reasignar
            File file = fileChooser.getSelectedFile();
            
            // CORRECCIÓN: Usar variable separada para el path final
            String filePath = file.getAbsolutePath();
            if (!filePath.toLowerCase().endsWith(".json")) {
                filePath += ".json";
                file = new File(filePath);
            }
            
            // CORRECCIÓN: Usar variable final para el worker
            final File finalFile = file;
            final String nombreArchivo = finalFile.getName();
            
            SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    logger.info("Iniciando exportación JSON a: " + finalFile.getAbsolutePath());
                    
                    List<modelo.persona> copiaContactos;
                    synchronized(contactosLock) {
                        copiaContactos = new ArrayList<>(contactos);
                    }
                    
                    logger.info("Exportando " + copiaContactos.size() + " contactos a JSON...");
                    boolean exito = JSONHandler.exportarContactosJSON(copiaContactos, finalFile.getAbsolutePath());
                    
                    if (exito) {
                        logger.info("Exportación JSON completada: " + copiaContactos.size() + " contactos");
                    } else {
                        logger.warning("Exportación JSON falló");
                    }
                    
                    return exito;
                }
                
                @Override
                protected void done() {
                    try {
                        boolean exito = get();
                        if (exito) {
                            mostrarNotificacion("Contactos exportados a JSON exitosamente: " + nombreArchivo);
                            logger.info("Exportación JSON completada con éxito: " + nombreArchivo);
                        } else {
                            mostrarNotificacion("Error al exportar contactos a JSON");
                            logger.warning("Exportación JSON falló");
                        }
                    } catch (Exception ex) {
                        logger.log(Level.SEVERE, "Error durante exportación JSON", ex);
                        mostrarNotificacion("Error durante exportación JSON: " + ex.getMessage());
                    }
                }
            };
            worker.execute();
        } else {
            logger.info("Exportación JSON cancelada por el usuario");
        }
    }

    /**
     * NUEVO MÉTODO CORREGIDO: Importa contactos desde archivo JSON
     */
    public void importarJSON() {
        logger.info("Iniciando proceso de importación JSON...");
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Importar contactos desde JSON");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Archivos JSON", "json"));
        
        int resultado = fileChooser.showOpenDialog(vista);
        if (resultado == JFileChooser.APPROVE_OPTION) {
            final File file = fileChooser.getSelectedFile();
            final String nombreArchivo = file.getName();
            
            // Verificar que el archivo existe y es legible
            if (!file.exists() || !file.canRead()) {
                mostrarNotificacion("No se puede leer el archivo: " + nombreArchivo);
                logger.warning("No se puede leer el archivo: " + file.getAbsolutePath());
                return;
            }
            
            SwingWorker<List<modelo.persona>, Void> worker = new SwingWorker<List<modelo.persona>, Void>() {
                @Override
                protected List<modelo.persona> doInBackground() throws Exception {
                    logger.info("Iniciando importación JSON desde: " + file.getAbsolutePath());
                    return JSONHandler.importarContactosJSON(file.getAbsolutePath());
                }
                
                @Override
                protected void done() {
                    try {
                        List<modelo.persona> contactosImportados = get();
                        if (!contactosImportados.isEmpty()) {
                            int contactosAgregados = 0;
                            int contactosDuplicados = 0;
                            
                            synchronized(contactosLock) {
                                // Evitar duplicados
                                for (modelo.persona nuevo : contactosImportados) {
                                    boolean existe = false;
                                    for (modelo.persona existente : contactos) {
                                        if (existente.getEmail().equalsIgnoreCase(nuevo.getEmail()) || 
                                            existente.getTelefono().equals(nuevo.getTelefono())) {
                                            existe = true;
                                            contactosDuplicados++;
                                            logger.info("Contacto duplicado omitido: " + nuevo.getEmail());
                                            break;
                                        }
                                    }
                                    if (!existe) {
                                        contactos.add(nuevo);
                                        contactosAgregados++;
                                        logger.info("Contacto importado: " + nuevo.getEmail());
                                    }
                                }
                            }
                            
                            if (contactosAgregados > 0) {
                                guardarContactosEnArchivo();
                                actualizarListaContactos();
                                mostrarNotificacion("Importación JSON exitosa: " + contactosAgregados + 
                                    " contactos agregados, " + contactosDuplicados + " duplicados omitidos");
                                logger.info("Importación JSON completada: " + contactosAgregados + " contactos agregados, " + contactosDuplicados + " duplicados");
                            } else {
                                mostrarNotificacion("No se agregaron contactos nuevos (todos eran duplicados)");
                                logger.info("Importación JSON: todos los contactos eran duplicados");
                            }
                        } else {
                            mostrarNotificacion("El archivo JSON está vacío o no contiene contactos válidos");
                            logger.warning("Importación JSON: archivo vacío o inválido");
                        }
                    } catch (Exception ex) {
                        logger.log(Level.SEVERE, "Error durante importación JSON", ex);
                        mostrarNotificacion("Error durante importación JSON: " + ex.getMessage());
                    }
                }
            };
            worker.execute();
        } else {
            logger.info("Importación JSON cancelada por el usuario");
        }
    }

    // ========== MÉTODOS EXISTENTES (sin cambios) ==========
    
    private void configurarBusqueda() {
        vista.txt_buscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { programarBusqueda(); }
            public void removeUpdate(DocumentEvent e) { programarBusqueda(); }
            public void changedUpdate(DocumentEvent e) { programarBusqueda(); }
        });
        
        busquedaTimer = new javax.swing.Timer(300, e -> realizarBusqueda());
        busquedaTimer.setRepeats(false);
    }

    public void agregarContacto() {
        String nombre = vista.txt_nombres.getText().trim();
        String telefono = vista.txt_telefono.getText().trim();
        String email = vista.txt_email.getText().trim();
        String categoria = (String) vista.cmb_categoria.getSelectedItem();
        boolean favorito = vista.chb_favorito.isSelected();

        if(nombre.isEmpty() || telefono.isEmpty() || email.isEmpty() || "Elija una Categoria".equals(categoria)) {
            mostrarNotificacion("Todos los campos deben ser llenados y debe seleccionar una categoría");
            return;
        }

        if(!validarEmail(email)) {
            mostrarNotificacion("Formato de email inválido");
            return;
        }

        vista.btn_add.setEnabled(false);
        vista.btn_add.setText("Validando...");

        SwingWorker<Boolean, String> validacionWorker = new SwingWorker<Boolean, String>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                publish("Iniciando validación de contacto...");
                Thread.sleep(500);
                
                synchronized(contactosLock) {
                    for(modelo.persona contacto : contactos) {
                        if(contacto.getEmail().equalsIgnoreCase(email)) {
                            publish("Validación fallida: Email ya existe");
                            return false;
                        }
                        if(contacto.getTelefono().equals(telefono)) {
                            publish("Validación fallida: Teléfono ya existe");
                            return false;
                        }
                    }
                }
                publish("Validación exitosa: Contacto único");
                return true;
            }

            @Override
            protected void process(List<String> chunks) {
                for (String message : chunks) {
                    logger.info(message);
                }
            }

            @Override
            protected void done() {
                try {
                    boolean esValido = get();
                    SwingUtilities.invokeLater(() -> {
                        if(esValido) {
                            modelo.persona p = new modelo.persona(nombre, telefono, email, categoria, favorito);
                            synchronized(contactosLock) {
                                contactos.add(p);
                            }
                            guardarContactosEnArchivo();
                            actualizarListaContactos();
                            limpiarCampos();
                            mostrarNotificacion("Contacto guardado con éxito");
                            logger.info("Contacto agregado exitosamente: " + email);
                        } else {
                            mostrarNotificacion("El contacto ya existe (email o teléfono duplicado)");
                        }
                        vista.btn_add.setEnabled(true);
                        vista.btn_add.setText("AGREGAR");
                    });
                } catch (Exception ex) {
                    logger.log(Level.SEVERE, "Error en validación de contacto", ex);
                    SwingUtilities.invokeLater(() -> {
                        vista.btn_add.setEnabled(true);
                        vista.btn_add.setText("AGREGAR");
                        mostrarNotificacion("Error al validar contacto: " + ex.getMessage());
                    });
                }
            }
        };
        validacionWorker.execute();
    }

    private boolean validarEmail(String email) {
        return email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    private void programarBusqueda() {
        if (busquedaTimer.isRunning()) {
            busquedaTimer.restart();
        } else {
            busquedaTimer.start();
        }
    }

    private void realizarBusqueda() {
        final String texto = vista.txt_buscar.getText().toLowerCase();
        
        if (texto.isEmpty()) {
            actualizarListaContactos();
            return;
        }
        
        SwingWorker<DefaultListModel<String>, Void> busquedaWorker = 
            new SwingWorker<DefaultListModel<String>, Void>() {
            
            @Override
            protected DefaultListModel<String> doInBackground() throws Exception {
                logger.info("Iniciando búsqueda asíncrona: " + texto);
                DefaultListModel<String> model = new DefaultListModel<>();
                
                synchronized(contactos) {
                    for(modelo.persona c : contactos) {
                        if(Thread.currentThread().isInterrupted()) {
                            logger.info("Búsqueda interrumpida");
                            return model;
                        }
                        
                        if(c.getNombre().toLowerCase().contains(texto) ||
                           c.getEmail().toLowerCase().contains(texto) ||
                           c.getTelefono().contains(texto)) {
                            model.addElement(c.formatoLista());
                        }
                    }
                }
                logger.info("Búsqueda completada: " + model.size() + " resultados");
                return model;
            }

            @Override
            protected void done() {
                try {
                    DefaultListModel<String> model = get();
                    SwingUtilities.invokeLater(() -> {
                        vista.lst_contactos.setModel(model);
                        mostrarNotificacionTransitoria("Búsqueda completada: " + model.size() + " contactos encontrados");
                    });
                } catch (Exception ex) {
                    logger.log(Level.WARNING, "Error en búsqueda asíncrona", ex);
                    SwingUtilities.invokeLater(() -> {
                        mostrarNotificacion("Error en búsqueda: " + ex.getMessage());
                    });
                }
            }
        };
        busquedaWorker.execute();
    }

    private boolean bloquearContactoParaEdicion(String email) {
        try {
            ReentrantLock lock = locksContactos.computeIfAbsent(email, k -> new ReentrantLock());
            boolean adquirido = lock.tryLock(TIMEOUT_EDICION, TimeUnit.MILLISECONDS);
            if (adquirido) {
                logger.info("Lock adquirido para: " + email);
            } else {
                logger.warning("Timeout al adquirir lock para: " + email);
            }
            return adquirido;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warning("Interrupción al adquirir lock para: " + email);
            return false;
        }
    }

    private void liberarContacto(String email) {
        ReentrantLock lock = locksContactos.get(email);
        if (lock != null && lock.isHeldByCurrentThread()) {
            lock.unlock();
            logger.info("Lock liberado para: " + email);
        }
    }

    private boolean estaSiendoEditado(String email) {
        ReentrantLock lock = locksContactos.get(email);
        return lock != null && lock.isLocked();
    }

    public void iniciarModificacionContacto() {
        int selectedIndex = vista.lst_contactos.getSelectedIndex();
        if(selectedIndex == -1) {
            mostrarNotificacion("Seleccione un contacto para modificar");
            return;
        }

        contactoSeleccionadoIndex = selectedIndex;
        modelo.persona contactoSeleccionado;
        
        synchronized(contactosLock) {
            if(selectedIndex < contactos.size()) {
                contactoSeleccionado = contactos.get(selectedIndex);
            } else {
                mostrarNotificacion("Contacto no encontrado");
                return;
            }
        }

        if(estaSiendoEditado(contactoSeleccionado.getEmail())) {
            mostrarNotificacion("El contacto está siendo editado por otro proceso. Intente más tarde.");
            return;
        }

        if(!bloquearContactoParaEdicion(contactoSeleccionado.getEmail())) {
            mostrarNotificacion("No se pudo bloquear el contacto para edición. Intente nuevamente.");
            return;
        }

        SwingUtilities.invokeLater(() -> {
            vista.txt_nombres.setText(contactoSeleccionado.getNombre());
            vista.txt_telefono.setText(contactoSeleccionado.getTelefono());
            vista.txt_email.setText(contactoSeleccionado.getEmail());
            vista.cmb_categoria.setSelectedItem(contactoSeleccionado.getCategoria());
            vista.chb_favorito.setSelected(contactoSeleccionado.isFavorito());
            
            vista.btn_add.setEnabled(false);
            vista.btn_modificar.setEnabled(false);
            vista.btn_eliminar.setText("CANCELAR");
            
            if (vista.btn_confirmar != null) {
                vista.btn_confirmar.setVisible(true);
            }
            
            mostrarNotificacionTransitoria("Modo edición activado para: " + contactoSeleccionado.getNombre());
        });
    }

    public void modificarContacto() {
        if(contactoSeleccionadoIndex == -1) {
            mostrarNotificacion("No hay contacto seleccionado para modificar");
            return;
        }

        String nombre = vista.txt_nombres.getText().trim();
        String telefono = vista.txt_telefono.getText().trim();
        String email = vista.txt_email.getText().trim();
        String categoria = (String) vista.cmb_categoria.getSelectedItem();
        boolean favorito = vista.chb_favorito.isSelected();

        if(nombre.isEmpty() || telefono.isEmpty() || email.isEmpty() || "Elija una Categoria".equals(categoria)) {
            mostrarNotificacion("Todos los campos deben ser llenados");
            return;
        }

        if(!validarEmail(email)) {
            mostrarNotificacion("Formato de email inválido");
            return;
        }

        String emailOriginal;
        synchronized(contactosLock) {
            if(contactoSeleccionadoIndex < contactos.size()) {
                emailOriginal = contactos.get(contactoSeleccionadoIndex).getEmail();
            } else {
                mostrarNotificacion("Contacto no encontrado");
                return;
            }
        }

        executor.submit(() -> {
            try {
                boolean exito = false;
                synchronized(contactosLock) {
                    if(contactoSeleccionadoIndex < contactos.size()) {
                        modelo.persona contactoActual = contactos.get(contactoSeleccionadoIndex);
                        
                        boolean existeDuplicado = false;
                        for(int i = 0; i < contactos.size(); i++) {
                            if(i != contactoSeleccionadoIndex) {
                                modelo.persona otroContacto = contactos.get(i);
                                if(otroContacto.getEmail().equalsIgnoreCase(email) || 
                                   otroContacto.getTelefono().equals(telefono)) {
                                    existeDuplicado = true;
                                    break;
                                }
                            }
                        }
                        
                        if(!existeDuplicado) {
                            modelo.persona contactoActualizado = new modelo.persona(nombre, telefono, email, categoria, favorito);
                            contactos.set(contactoSeleccionadoIndex, contactoActualizado);
                            guardarContactosEnArchivo();
                            exito = true;
                            logger.info("Contacto modificado exitosamente: " + email);
                        } else {
                            SwingUtilities.invokeLater(() -> {
                                mostrarNotificacion("Ya existe otro contacto con el mismo email o teléfono");
                            });
                        }
                    }
                }
                
                if(exito) {
                    SwingUtilities.invokeLater(() -> {
                        actualizarListaContactos();
                        limpiarCampos();
                        resetearBotones();
                        mostrarNotificacion("Contacto modificado con éxito");
                    });
                }
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Error al modificar contacto", e);
                SwingUtilities.invokeLater(() -> {
                    mostrarNotificacion("Error al modificar contacto: " + e.getMessage());
                });
            } finally {
                liberarContacto(emailOriginal);
                if (!emailOriginal.equals(email)) {
                    liberarContacto(email);
                }
            }
        });
    }

    public void cancelarModificacion() {
        if(contactoSeleccionadoIndex != -1) {
            synchronized(contactosLock) {
                if(contactoSeleccionadoIndex < contactos.size()) {
                    String email = contactos.get(contactoSeleccionadoIndex).getEmail();
                    liberarContacto(email);
                    logger.info("Edición cancelada para: " + email);
                }
            }
        }
        resetearBotones();
        limpiarCampos();
        mostrarNotificacionTransitoria("Edición cancelada");
    }
	
    private void resetearBotones() {
        SwingUtilities.invokeLater(() -> {
            vista.btn_add.setEnabled(true);
            vista.btn_modificar.setEnabled(true);
            vista.btn_modificar.setText("MODIFICAR");
            vista.btn_eliminar.setText("ELIMINAR");
            
            if (vista.btn_confirmar != null) {
                vista.btn_confirmar.setVisible(false);
            }
            
            contactoSeleccionadoIndex = -1;
        });
    }

    public void eliminarContacto() {
        if("CANCELAR".equals(vista.btn_eliminar.getText())) {
            cancelarModificacion();
            return;
        }

        int selectedIndex = vista.lst_contactos.getSelectedIndex();
        if(selectedIndex == -1) {
            mostrarNotificacion("Seleccione un contacto para eliminar");
            return;
        }

        int confirmacion = JOptionPane.showConfirmDialog(vista, 
            "¿Está seguro de eliminar este contacto?", "Confirmar eliminación", 
            JOptionPane.YES_NO_OPTION);
        
        if(confirmacion == JOptionPane.YES_OPTION) {
            final boolean[] mensajeMostrado = {false};
            
            executor.submit(() -> {
                modelo.persona contactoEliminado = null;
                try {
                    synchronized(contactosLock) {
                        if(selectedIndex < contactos.size()) {
                            contactoEliminado = contactos.remove(selectedIndex);
                            guardarContactosEnArchivo();
                            logger.info("Contacto eliminado: " + 
                                (contactoEliminado != null ? contactoEliminado.getEmail() : "desconocido"));
                        }
                    }
                    
                    SwingUtilities.invokeLater(() -> {
                        actualizarListaContactos();
                        if (!mensajeMostrado[0]) {
                            mostrarNotificacion("Contacto eliminado con éxito");
                            mensajeMostrado[0] = true;
                        }
                    });
                } catch (Exception e) {
                    logger.log(Level.SEVERE, "Error al eliminar contacto", e);
                    SwingUtilities.invokeLater(() -> {
                        if (!mensajeMostrado[0]) {
                            mostrarNotificacion("Error al eliminar contacto: " + e.getMessage());
                            mensajeMostrado[0] = true;
                        }
                    });
                } finally {
                    if (contactoEliminado != null) {
                        liberarContacto(contactoEliminado.getEmail());
                    }
                }
            });
        }
    }

    public void exportarCSV() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("contactos_exportados.csv"));
        
        if (fileChooser.showSaveDialog(vista) == JFileChooser.APPROVE_OPTION) {
            final File file = fileChooser.getSelectedFile();
            
            SwingWorker<Void, Integer> exportWorker = new SwingWorker<Void, Integer>() {
                @Override
                protected Void doInBackground() throws Exception {
                    logger.info("Iniciando exportación CSV a: " + file.getAbsolutePath());
                    
                    synchronized(exportLock) {
                        try (PrintWriter pw = new PrintWriter(file, "UTF-8")) {
                            pw.print('\uFEFF');
                            pw.println("Nombre,Telefono,Email,Categoria,Favorito");
                            
                            List<modelo.persona> copiaContactos;
                            synchronized(contactosLock) {
                                copiaContactos = new ArrayList<>(contactos);
                            }
                            
                            int total = copiaContactos.size();
                            for (int i = 0; i < total; i++) {
                                if (isCancelled()) {
                                    logger.info("Exportación cancelada por usuario");
                                    return null;
                                }
                                
                                modelo.persona contacto = copiaContactos.get(i);
                                String fila = String.format("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"",
                                    escapeCSV(contacto.getNombre()),
                                    escapeCSV(contacto.getTelefono()),
                                    escapeCSV(contacto.getEmail()),
                                    escapeCSV(contacto.getCategoria()),
                                    contacto.isFavorito() ? "Sí" : "No");
                                pw.println(fila);
                                
                                int progreso = (i + 1) * 100 / total;
                                publish(progreso);
                                
                                Thread.sleep(10);
                            }
                            logger.info("Exportación CSV completada: " + total + " contactos");
                        } catch (IOException ex) {
                            logger.log(Level.SEVERE, "Error en exportación CSV", ex);
                            SwingUtilities.invokeLater(() -> 
                                mostrarNotificacion("Error al exportar CSV: " + ex.getMessage()));
                        } catch (Exception ex) {
                            logger.log(Level.SEVERE, "Error inesperado en exportación CSV", ex);
                            throw ex;
                        }
                    }
                    return null;
                }

                @Override
                protected void process(List<Integer> chunks) {
                    if (!chunks.isEmpty()) {
                        vista.progressBar.setValue(chunks.get(chunks.size() - 1));
                    }
                }

                @Override
                protected void done() {
                    SwingUtilities.invokeLater(() -> {
                        vista.progressBar.setValue(0);
                        try {
                            if (!isCancelled()) {
                                mostrarNotificacion("Exportación CSV completada: " + file.getName());
                            }
                        } catch (Exception ex) {
                            mostrarNotificacion("Error durante exportación CSV: " + ex.getMessage());
                        }
                    });
                }
            };
            exportWorker.execute();
        }
    }

    private String escapeCSV(String value) {
        if (value == null) return "";
        return value.replace("\"", "\"\"");
    }

    public void importarContactos() {
        vista.modeloTabla.setRowCount(0);
        
        SwingWorker<Void, Object[]> worker = new SwingWorker<Void, Object[]>() {
            @Override
            protected Void doInBackground() throws Exception {
                logger.info("Iniciando importación a tabla");
                List<modelo.persona> copiaContactos;
                synchronized(contactosLock) {
                    copiaContactos = new ArrayList<>(contactos);
                }
                
                int total = copiaContactos.size();
                for (int i = 0; i < total; i++) {
                    if (isCancelled()) {
                        return null;
                    }
                    
                    modelo.persona p = copiaContactos.get(i);
                    Object[] fila = {p.getNombre(), p.getTelefono(), p.getEmail(), 
                                   p.getCategoria(), p.isFavorito() ? "Sí" : "No"};
                    publish(fila);
                    
                    int progreso = (i + 1) * 100 / total;
                    setProgress(progreso);
                    Thread.sleep(20);
                }
                logger.info("Importación a tabla completada: " + total + " contactos");
                return null;
            }
            
            @Override
            protected void process(List<Object[]> chunks) {
                for (Object[] fila : chunks) {
                    vista.modeloTabla.addRow(fila);
                }
            }
            
            @Override
            protected void done() {
                vista.progressBar.setValue(100);
                try {
                    if (!isCancelled()) {
                        mostrarNotificacion("Datos importados correctamente: " + 
                            vista.modeloTabla.getRowCount() + " contactos");
                    }
                } catch (Exception ex) {
                    mostrarNotificacion("Error durante importación: " + ex.getMessage());
                }
            }
        };
        
        worker.addPropertyChangeListener(evt -> {
            if ("progress".equals(evt.getPropertyName())) {
                vista.progressBar.setValue((Integer) evt.getNewValue());
            }
        });
        worker.execute();
    }

    private void mostrarNotificacion(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(vista, mensaje, "Notificación", 
                JOptionPane.INFORMATION_MESSAGE);
            logger.info("Notificación: " + mensaje);
        });
    }

    private void mostrarNotificacionTransitoria(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            logger.info("Notificación transitoria: " + mensaje);
        });
    }

    public void filtrarCategoria() {
        String cat = (String) vista.cmbFiltrarCat.getSelectedItem();
        if ("Todos".equals(cat)) {
            ((javax.swing.table.TableRowSorter<?>) vista.tablaContactos.getRowSorter()).setRowFilter(null);
        } else {
            ((javax.swing.table.TableRowSorter<?>) vista.tablaContactos.getRowSorter())
                    .setRowFilter(RowFilter.regexFilter("^" + cat + "$", 3));
        }
    }

    private void cargarContactosExistentes() {
        try {
            modelo.personaDAO dao = new modelo.personaDAO(new modelo.persona());
            synchronized(contactosLock) {
                contactos = dao.leerArchivo();
            }
            actualizarListaContactos();
            logger.info("Contactos cargados: " + contactos.size());
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Error al cargar contactos", e);
            mostrarNotificacion("Error al cargar contactos existentes: " + e.getMessage());
            contactos = new ArrayList<>();
        }
    }

    private void guardarContactosEnArchivo() {
        try {
            modelo.personaDAO dao = new modelo.personaDAO(new modelo.persona());
            List<modelo.persona> copiaContactos;
            synchronized(contactosLock) {
                copiaContactos = new ArrayList<>(contactos);
            }
            dao.actualizarContactos(copiaContactos);
            logger.info("Contactos guardados en archivo: " + copiaContactos.size());
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Error al guardar contactos", e);
            mostrarNotificacion("Error al guardar contactos: " + e.getMessage());
        }
    }

    private void actualizarListaContactos() {
        DefaultListModel<String> modelList = new DefaultListModel<>();
        synchronized(contactosLock) {
            for(modelo.persona c : contactos) {
                modelList.addElement(c.formatoLista());
            }
        }
        vista.lst_contactos.setModel(modelList);
    }

    private void limpiarCampos() {
        SwingUtilities.invokeLater(() -> {
            vista.txt_nombres.setText("");
            vista.txt_telefono.setText("");
            vista.txt_email.setText("");
            vista.cmb_categoria.setSelectedIndex(0);
            vista.chb_favorito.setSelected(false);
        });
    }

    private void inicializarMenuContextual() {
        vista.tablaContactos.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (e.isPopupTrigger()) {
                    vista.menuTabla.show(e.getComponent(), e.getX(), e.getY());
                }
            }
            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                if (e.isPopupTrigger()) {
                    vista.menuTabla.show(e.getComponent(), e.getX(), e.getY());
                }
            }
        });

        vista.menuModificar.addActionListener(e -> modificarContactoSeleccionado());
        vista.menuEliminar.addActionListener(e -> eliminarContactoSeleccionado());
    }

    private void modificarContactoSeleccionado() {
        int selectedRow = vista.tablaContactos.getSelectedRow();
        if(selectedRow != -1) {
            String nombre = (String) vista.modeloTabla.getValueAt(selectedRow, 0);
            synchronized(contactosLock) {
                for(int i = 0; i < contactos.size(); i++) {
                    if(contactos.get(i).getNombre().equals(nombre)) {
                        vista.lst_contactos.setSelectedIndex(i);
                        vista.tabbedPane.setSelectedIndex(0);
                        iniciarModificacionContacto();
                        break;
                    }
                }
            }
        }
    }

    private void eliminarContactoSeleccionado() {
        int selectedRow = vista.tablaContactos.getSelectedRow();
        if(selectedRow != -1) {
            String nombre = (String) vista.modeloTabla.getValueAt(selectedRow, 0);
            synchronized(contactosLock) {
                for(int i = 0; i < contactos.size(); i++) {
                    if(contactos.get(i).getNombre().equals(nombre)) {
                        vista.lst_contactos.setSelectedIndex(i);
                        vista.tabbedPane.setSelectedIndex(0);
                        eliminarContacto();
                        break;
                    }
                }
            }
        }
    }

    public void cerrarRecursos() {
        logger.info("Cerrando recursos del controlador");
        
        synchronized(locksContactos) {
            for (Map.Entry<String, ReentrantLock> entry : locksContactos.entrySet()) {
                ReentrantLock lock = entry.getValue();
                if (lock.isLocked()) {
                    logger.warning("Lock aún activo para: " + entry.getKey());
                    while (lock.isLocked() && lock.getHoldCount() > 0) {
                        lock.unlock();
                    }
                }
            }
            locksContactos.clear();
        }
        
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                logger.warning("ExecutorService no terminó en 5 segundos, forzando shutdown");
                executor.shutdownNow();
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                    logger.severe("ExecutorService no pudo ser terminado");
                }
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            logger.severe("Interrupción durante cierre de ExecutorService");
        }
        
        logger.info("Recursos del controlador cerrados exitosamente");
    }

    public void cambiarPestana(int indice) {
        vista.tabbedPane.setSelectedIndex(indice);
    }
}