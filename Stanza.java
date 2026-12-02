import java.util.ArrayList;
import java.util.Random;

public class Stanza {
    private int pin;
    private int viteIniziali; // 1..5
    private int maxGiocatori; // 2..30
    private int secondiAzione; // timer per la mossa
    private int secondiKick; // time-out di espulsione

    private int indiceMazziere; // Lo inizializziamo a 1
    private boolean isPlaying; // true se hanno iniziato a giocare

    private ArrayList<Giocatore> giocatoriStanza;
    private ArrayList<Carta> mazzo;

    // dati scelti dal primo giocatore quando crea la stanza
    public Stanza(int pin, int viteIniziali, int maxGiocatori, int secondiAzione, int secondiKick) {
        this.pin = pin;
        this.viteIniziali = viteIniziali;
        this.maxGiocatori = maxGiocatori;
        this.secondiAzione = secondiAzione;
        this.secondiKick = secondiKick;
        this.indiceMazziere = 1;
        this.isPlaying = false;
        this.giocatoriStanza = new ArrayList<>(); // all'inizio nessun giocatore
        this.mazzo = new ArrayList<>(); // il mazzo si riempie dopo

        // quando costruisco la stanza creo il mazzo
        costruisciMazzo();
    }

    private void costruisciMazzo() {
        String[] semi = {"Coppe", "Denari", "Spade", "Bastoni"};
        Random random = new Random();

        while (mazzo.size() < 40) {
            int s = random.nextInt(4) + 1;       // da 1 a 4
            int numero = random.nextInt(10) + 1; // da 1 a 10
            String seme = semi[s - 1];

            if (!giaPresente(numero, seme)) {
                mazzo.add(new Carta(numero, seme));
            }
        }

        // aggiungo in punto a caso carta preside (si comporta come carlo acutis), porchetta, carlo acutis, cocacolafake, ideatore in posizione random
        // la prima volta lo deve inserire tra 0 e 39, la seconda tra 0 e 40, la terza tra 0 e 41
    }

    // controlla se nel mazzo c'è già una carta con quel numero e quel seme
    private boolean giaPresente(int numero, String seme) {
        for (Carta c : mazzo) {
            if (c.getNumero() == numero && c.getSeme().equals(seme)) {
                return true;
            }
        }
        return false;
    }

    // ###### GET ######
    public int getPin() {
        return pin;
    }

    public int getViteIniziali() {
        return viteIniziali;
    }

    public int getMaxNumGiocatori() {
        return maxGiocatori;
    }

    public int getSecondiAzione() {
        return secondiAzione;
    }

    public int getSecondiKick() {
        return secondiKick;
    }

    public int getIndiceMazziere() {
        return indiceMazziere;
    }

    public boolean getIsPlaying() {
        return isPlaying;
    }

    public ArrayList<Giocatore> getGiocatoriStanza() {
        return giocatoriStanza;
    }

    public int getNumGiocatoriStanza() {
        return giocatoriStanza.size(); // size() conta gia' tutti gli elementi (indice 0 compreso)
    }

    public ArrayList<Carta> getMazzo() {
        return mazzo;
    }

    // ###### SET ######
    public void setPin(int pin) {
        this.pin = pin;
    }

    public void setViteIniziali(int viteIniziali) {
        this.viteIniziali = viteIniziali;
    }

    public void setMaxGiocatori(int maxGiocatori) {
        this.maxGiocatori = maxGiocatori;
    }

    public void setSecondiAzione(int secondiAzione) {
        this.secondiAzione = secondiAzione;
    }

    public void setSecondiKick(int secondiKick) {
        this.secondiKick = secondiKick;
    }

    public void setIndiceMazziere(int indiceMazziere) {
        this.indiceMazziere = indiceMazziere;
    }

    public void setIsPLaying(boolean val) {
        this.isPlaying = val;
    }

    public void setGiocatoriStanza(ArrayList<Giocatore> giocatoriStanza) {
        this.giocatoriStanza = giocatoriStanza;
    }

    public void setMazzo(ArrayList<Carta> mazzo) {
        this.mazzo = mazzo;
    }
}
