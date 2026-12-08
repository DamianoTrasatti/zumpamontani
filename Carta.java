public class Carta {
    private int numero; // 1..10 (0 = carta speciale, senza numero)
    // "Denari", "Spade", "Coppe" o "Bastoni"
    // per le speciali e' il nome: "preside", "carloacutis", "porchetta", "cocacolafake", "ideatore"
    private String seme;
    private String percorso_immagine;

    public Carta(int numero, String seme) {
        cambiaCarta(numero, seme);
    }

    // cambia completamente la carta: numero, seme e immagine
    public void cambiaCarta(int numero, String seme) {
        this.numero = numero;
        this.seme = seme;
        this.percorso_immagine = calcolaPercorso(this.numero, this.seme);
    }

    // es. 1 Bastoni -> image/Bastoni01.png
    // seme deve arrivare scritto bene! Bastoni no BASTONI no bastoni
    private String calcolaPercorso(int numero, String seme) {
        // carte speciali: non hanno numero, l'immagine ha il nome della carta
        // es. preside -> image/preside.png
        if (seme.equals("preside") || seme.equals("carloacutis") || seme.equals("porchetta")
                || seme.equals("cocacolafake") || seme.equals("ideatore")) {
            return "image/" + seme + ".png";
        }

        String numeroDueCifre = String.format("%02d", numero); // 1 -> 01
        return "image/" + seme + numeroDueCifre + ".png";
    }

    // NON USATO: nel gioco conta solo il numero, il seme non da' punti
    // punteggio = numero * moltiplicatore del seme
    /*
    private int calcolaPunteggio(int numero, String seme) {
        int moltiplicatore = 0; // il compilatore richiede un valore iniziale
        switch (seme) {
            case "Denari":
                moltiplicatore = 4;
                break;
            case "Spade":
                moltiplicatore = 3;
                break;
            case "Coppe":
                moltiplicatore = 2;
                break;
            case "Bastoni":
                moltiplicatore = 1;
                break;
        }
        return numero * moltiplicatore;
    }
    */

    // ###### GET ######
    public int getNumero() {
        return numero;
    }

    public String getSeme() {
        return seme;
    }

    public String getPercorsoImmagineCarta() {
        return percorso_immagine;
    }

    // ###### SET ######
    // attenzione: setNumero NON ricalcola l'immagine (per cambiare carta usare cambiaCarta)
    public void setNumero(int numero) {
        this.numero = numero;
    }

    public void setPercorsoImmagineCarta(String percorso_immagine) {
        this.percorso_immagine = percorso_immagine;
    }

}
