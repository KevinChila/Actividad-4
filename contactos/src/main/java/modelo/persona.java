package modelo;

import com.google.gson.annotations.SerializedName;

/**
 * Clase que representa un contacto en la aplicación de gestión de contactos.
 * Incluye soporte para serialización JSON con anotaciones Gson.
 * 
 * @author Kevin
 * 
 */
public class persona {
    
    @SerializedName("nombre")
    private String nombre;
    
    @SerializedName("telefono")
    private String telefono;
    
    @SerializedName("email")
    private String email;
    
    @SerializedName("categoria")
    private String categoria;
    
    @SerializedName("favorito")
    private boolean favorito;
    
    /**
     * Constructor sin parámetros - REQUERIDO para serialización JSON
     */
    public persona() {
        super();
        this.nombre = "";
        this.telefono = "";
        this.email = "";
        this.categoria = "";
        this.favorito = false;
    }
    
    /**
     * Constructor con parámetros
     */
    public persona(String nombre, String telefono, String email, String categoria, boolean favorito) {
        super();
        this.nombre = nombre;
        this.telefono = telefono;
        this.email = email;
        this.categoria = categoria;
        this.favorito = favorito;
    }
    
    // Getters y Setters - REQUERIDOS para serialización JSON
    
    public String getNombre() {
        return nombre;
    }
    
    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
    
    public String getTelefono() {
        return telefono;
    }
    
    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getCategoria() {
        return categoria;
    }
    
    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }
    
    public boolean isFavorito() {
        return favorito;
    }
    
    public void setFavorito(boolean favorito) {
        this.favorito = favorito;
    }
    
    /**
     * Formato para archivo CSV
     */
    public String datosContacto() {
        String contacto = String.format("%s;%s;%s;%s;%s", nombre, telefono, email, categoria, favorito);
        return contacto;
    }
    
    /**
     * Formato para visualización en lista
     */
    public String formatoLista() {
        String contacto = String.format("%-40s%-40s%-40s%-40s", nombre, telefono, email, categoria);
        return contacto;
    }
    
    /**
     * Método para validar si el contacto es válido
     */
    public boolean esValido() {
        return nombre != null && !nombre.trim().isEmpty() &&
               telefono != null && !telefono.trim().isEmpty() &&
               email != null && !email.trim().isEmpty() &&
               categoria != null && !categoria.trim().isEmpty();
    }
    
    /**
     * Método para validar formato de email
     */
    public boolean emailValido() {
        if (email == null) return false;
        return email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        persona other = (persona) obj;
        return email.equalsIgnoreCase(other.email) || telefono.equals(other.telefono);
    }
    
    @Override
    public int hashCode() {
        return (email.toLowerCase() + telefono).hashCode();
    }
    
    @Override
    public String toString() {
        return String.format("Persona{nombre='%s', telefono='%s', email='%s', categoria='%s', favorito=%s}",
                nombre, telefono, email, categoria, favorito);
    }
    
    /**
     * NUEVO: Método para obtener representación JSON del contacto
     */
    public String toJSON() {
        return String.format("{\"nombre\":\"%s\",\"telefono\":\"%s\",\"email\":\"%s\",\"categoria\":\"%s\",\"favorito\":%s}",
                escapeJSON(nombre), escapeJSON(telefono), escapeJSON(email), escapeJSON(categoria), favorito);
    }
    
    /**
     * NUEVO: Método auxiliar para escapar caracteres especiales en JSON
     */
    private String escapeJSON(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\b", "\\b")
                   .replace("\f", "\\f")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
    
    /**
     * NUEVO: Método para crear contacto desde JSON (alternativo)
     */
    public static persona fromJSON(String json) {
        // Este método sería implementado completamente con Gson
        // Se incluye como ejemplo de la funcionalidad
        try {
            // Simulación de deserialización
            if (json.contains("\"nombre\"")) {
                // En una implementación real, usaríamos Gson aquí
                return new persona();
            }
        } catch (Exception e) {
            System.err.println("Error al deserializar desde JSON: " + e.getMessage());
        }
        return null;
    }
}