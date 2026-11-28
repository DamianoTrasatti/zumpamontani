// dati di un giocatore come li vede il CLIENT (solo per disegnare il tavolo)
// niente DataOutputStream e niente lock: il client parla solo con il server
public class GiocatoreClient {
    private String nome;
    private int vite;
    private int indice; // posizione al tavolo, parte da 1 come sul server
    private Carta carta; // null = carta coperta (si vede il dorso)
    private boolean eliminato; // true quando ha finito le vite

    public GiocatoreClient(String nome, int vite, int indice) {
        this.nome = nome;
        this.vite = vite;
        this.indice = indice;
        this.carta = null; // all'inizio la carta e' coperta
        this.eliminato = false;
    }

    // ###### GET ######
    public String getNome() {
        return nome;
    }

    public int getVite() {
        return vite;
    }

    public int getIndice() {
        return indice;
    }

    public Carta getCarta() {
        return carta;
    }

    public boolean isEliminato() {
        return eliminato;
    }

    // ###### SET ######
    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setVite(int vite) {
        this.vite = vite;
    }

    public void setIndice(int indice) {
        this.indice = indice;
    }

    public void setCarta(Carta carta) {
        this.carta = carta;
    }

    public void setEliminato(boolean eliminato) {
        this.eliminato = eliminato;
    }
}
