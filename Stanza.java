import java.util.ArrayList;
import java.util.Random;

public class Stanza {
    private int pin;
    private int viteIniziali; // 1..5
    private int maxGiocatori; // 2..30
    private int secondiAzione; // timer per la mossa
    // private int secondiKick; // time-out di espulsione (TOLTO per ora: si usa solo il timer azione)

    private int indiceMazziere; // 1 alla prima mano, poi passa al prossimo in vita a ogni mano
    private boolean isPlaying; // true se hanno iniziato a giocare

    private int numeroMano = 1; // la partita parte dalla mano 1
    private int indiceTurnoGiocatore = 0; // indice del giocatore che deve muovere (0 = nessuno)

    private ArrayList<Giocatore> giocatoriStanza;
    private ArrayList<Carta> mazzo;

    // indici dei giocatori che si sono disconnessi durante la mano in corso:
    // restano in gioco fino a fine mano (il server tiene la carta per loro),
    // poi diventano eliminati prima di contare le carte
    private ArrayList<Integer> disconnessi = new ArrayList<>();

    // dati scelti dal primo giocatore quando crea la stanza
    // (secondiKick tolto per ora dai parametri)
    public Stanza(int pin, int viteIniziali, int maxGiocatori, int secondiAzione /* , int secondiKick */) {
        this.pin = pin;
        this.viteIniziali = viteIniziali;
        this.maxGiocatori = maxGiocatori;
        this.secondiAzione = secondiAzione;
        // this.secondiKick = secondiKick;
        this.indiceMazziere = 1;
        this.isPlaying = false;
        this.giocatoriStanza = new ArrayList<>(); // all'inizio nessun giocatore
        this.mazzo = new ArrayList<>(); // vuoto: lo riempie costruisciMazzo() qui sotto

        // quando costruisco la stanza creo il mazzo
        costruisciMazzo();
    }

    // crea il mazzo da zero
    // si usa nel costruttore e quando le carte rimaste non bastano per una nuova
    // mano
    private void costruisciMazzo() {
        String[] semi = { "Coppe", "Denari", "Spade", "Bastoni" };
        Random random = new Random();

        // svuoto il mazzo: le carte vecchie rimaste si buttano via
        mazzo.clear();

        while (mazzo.size() < 40) {
            int s = random.nextInt(4) + 1; // da 1 a 4
            int numero = random.nextInt(10) + 1; // da 1 a 10
            String seme = semi[s - 1];

            if (!giaPresente(numero, seme)) {
                mazzo.add(new Carta(numero, seme));
            }
        }

        // carte speciali: non hanno numero (numero = 0), il seme e' il nome della carta
        // ognuna in una posizione a caso: nextInt(size + 1) va da 0 a size compreso
        // la prima tra 0 e 40, la seconda tra 0 e 41, e cosi' via
        // !!! LA CARTA SI PUO INSERIRE ANCHE ALLA FINE !!! (+1)
        mazzo.add(random.nextInt(mazzo.size() + 1), new Carta(0, "preside"));
        mazzo.add(random.nextInt(mazzo.size() + 1), new Carta(0, "carloacutis"));
        mazzo.add(random.nextInt(mazzo.size() + 1), new Carta(0, "porchetta"));
        mazzo.add(random.nextInt(mazzo.size() + 1), new Carta(0, "cocacolafake"));

        // ideatore per ultimo: entra solo se escono tutte e due le condizioni
        // probabilita' 1/2 * 1/10 = 5% ogni volta che si costruisce il mazzo
        if (random.nextBoolean()) {
            // prima condizione uscita: provo la seconda
            if (random.nextInt(10) == 6) {
                mazzo.add(random.nextInt(mazzo.size() + 1), new Carta(0, "ideatore"));
            }
        }
    }

    // controlla se nel mazzo c'è già una carta con quel numero e quel seme
    private boolean giaPresente(int numero, String seme) {
        for (Carta c : mazzo) {
            if (c.getNumero() == numero) {
                // stesso numero: controllo anche il seme
                if (c.getSeme().equals(seme)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ###### METODI PER LA MANO ######
    // ATTENZIONE: chiamarli solo quando si ha gia' il lock di Server.mutexStanze

    // prima di ogni mano controllo se le carte rimaste bastano, altrimenti
    // ricostruisco il mazzo
    // ne servono almeno: giocatori in vita + cavalli nel mazzo + 1 (per il
    // mazziere)
    public void preparaMazzo() {
        int giocatoriInVita = 0;
        for (Giocatore g : giocatoriStanza) {
            if (!g.isEliminato()) {
                giocatoriInVita++;
            }
        }

        // il numero di carte minimo che servono: n giocatori + n cavalli + 1 (per il
        // mazziere che scambia con il mazzo)
        if (mazzo.size() < giocatoriInVita + contaCavalli() + 1) {
            costruisciMazzo();
        }
    }

    // prende la prima carta del mazzo e la toglie: le carte giocate vanno via
    public Carta pescaCarta() {
        return mazzo.remove(0); // restituisce l'elemento eliminato
    }

    // conta i cavalli rimasti nel mazzo (cavallo = 9)
    public int contaCavalli() {
        int cavalli = 0;
        for (Carta c : mazzo) {
            if (c.getNumero() == 9) {
                cavalli++;
            }
        }
        return cavalli;
    }

    // restituisce il giocatore con quell'indice
    // gli indici dei giocatori partono da 1, le posizioni della lista da 0: per
    // questo -1
    public Giocatore getGiocatore(int indice) {
        return giocatoriStanza.get(indice - 1);
    }

    // riceve l'indice di un giocatore e restituisce l'indice del prossimo giocatore
    // in vita, girando in tondo (dopo l'ultimo si ricomincia dal primo) e saltando gli eliminati
    // se non trova nessun altro in vita restituisce lo stesso indice
    public int prossimoInVita(int indice) {
        // primo giro: dal giocatore dopo fino all'ultimo
        // (il giocatore con indice N sta in posizione N-1, quindi quello dopo sta in posizione N;
        // se indice e' l'ultimo giocatore questo for non parte nemmeno)
        for (int i = indice; i < giocatoriStanza.size(); i++) {
            Giocatore g = giocatoriStanza.get(i);
            if (!g.isEliminato()) {
                return g.getIndice();
            }
        }
        // secondo giro: si ricomincia dal primo (fino a lui compreso, controllato per ultimo)
        for (int i = 0; i < indice; i++) {
            Giocatore g = giocatoriStanza.get(i);
            if (!g.isEliminato()) {
                return g.getIndice();
            }
        }
        return indice; // nessun altro in vita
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

    // public int getSecondiKick() {
    //     return secondiKick;
    // }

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

    public ArrayList<Integer> getDisconnessi() {
        return disconnessi;
    }

    public int getNumeroMano() {
        return numeroMano;
    }

    public int getindiceTurnoGiocatore() {
        return indiceTurnoGiocatore;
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

    // public void setSecondiKick(int secondiKick) {
    //     this.secondiKick = secondiKick;
    // }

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

    public void setNumeroMano(int numeroMano) {
        this.numeroMano = numeroMano;
    }

    public void setindiceTurnoGiocatore(int indiceTurnoGiocatore) {
        this.indiceTurnoGiocatore = indiceTurnoGiocatore;
    }
}
