package ef.tinoco.sebastian;

public class PerfilMedico {
    private String alergias;
    private String grupoSanguineo;
    private String condicionesMedicas;
    private String domicilio;

    public PerfilMedico() {
        // Requerido por Firebase Realtime Database
    }

    public PerfilMedico(String alergias, String grupoSanguineo, String condicionesMedicas, String domicilio) {
        this.alergias = alergias;
        this.grupoSanguineo = grupoSanguineo;
        this.condicionesMedicas = condicionesMedicas;
        this.domicilio = domicilio;
    }

    public String getAlergias() {
        return alergias;
    }

    public void setAlergias(String alergias) {
        this.alergias = alergias;
    }

    public String getGrupoSanguineo() {
        return grupoSanguineo;
    }

    public void setGrupoSanguineo(String grupoSanguineo) {
        this.grupoSanguineo = grupoSanguineo;
    }

    public String getCondicionesMedicas() {
        return condicionesMedicas;
    }

    public void setCondicionesMedicas(String condicionesMedicas) {
        this.condicionesMedicas = condicionesMedicas;
    }

    public String getDomicilio() {
        return domicilio;
    }

    public void setDomicilio(String domicilio) {
        this.domicilio = domicilio;
    }
}
