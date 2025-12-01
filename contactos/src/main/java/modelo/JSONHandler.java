package modelo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Clase para manejar serialización y deserialización de contactos en formato JSON
 */
public class JSONHandler {
    private static final Logger logger = Logger.getLogger(JSONHandler.class.getName());
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final ObjectMapper jacksonMapper = new ObjectMapper();
    
    /**
     * Exporta la lista de contactos a un archivo JSON
     */
    public static boolean exportarContactosJSON(List<persona> contactos, String filePath) {
        try (FileWriter writer = new FileWriter(filePath)) {
            gson.toJson(contactos, writer);
            logger.info("Contactos exportados a JSON: " + filePath);
            return true;
        } catch (IOException e) {
            logger.severe("Error al exportar contactos a JSON: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Importa contactos desde un archivo JSON
     */
    public static List<persona> importarContactosJSON(String filePath) {
        try (FileReader reader = new FileReader(filePath)) {
            Type listType = new TypeToken<ArrayList<persona>>(){}.getType();
            List<persona> contactos = gson.fromJson(reader, listType);
            logger.info("Contactos importados desde JSON: " + contactos.size());
            return contactos;
        } catch (IOException e) {
            logger.severe("Error al importar contactos desde JSON: " + e.getMessage());
            return new ArrayList<>();
        }
    }
    
    /**
     * Serializa un contacto a formato JSON string
     */
    public static String serializarContacto(persona contacto) {
        return gson.toJson(contacto);
    }
    
    /**
     * Deserializa un contacto desde formato JSON string
     */
    public static persona deserializarContacto(String json) {
        return gson.fromJson(json, persona.class);
    }
    
    /**
     * Exporta usando Jackson (alternativa)
     */
    public static boolean exportarConJackson(List<persona> contactos, String filePath) {
        try {
            jacksonMapper.writerWithDefaultPrettyPrinter().writeValue(new File(filePath), contactos);
            logger.info("Contactos exportados con Jackson: " + filePath);
            return true;
        } catch (IOException e) {
            logger.severe("Error al exportar con Jackson: " + e.getMessage());
            return false;
        }
    }
}