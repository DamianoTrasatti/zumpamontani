import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.ArrayList;

public class GestioneServerDelClientThread extends Thread {
    Socket miosocket; // questo è il socket del client appena connesso
    BufferedReader inDalClient;
    DataOutputStream outVersoClient;
    String stringaRicevuta = null;

    // stanza e giocatore di questo client (null finche' non crea o entra)
    Stanza stanza = null;
    Giocatore giocatore = null;

    public GestioneServerDelClientThread(Socket clientSocket) {
        this.miosocket = clientSocket;

        // invoca automaticamente il metodo run()
        this.start();
    }

    @Override
    public void run() {
        try {
            inDalClient = new BufferedReader(new InputStreamReader(miosocket.getInputStream()));
            outVersoClient = new DataOutputStream(miosocket.getOutputStream());

            // messaggi possibili dal client
            // CREA-Nome-Pin-MaxGicoatori-Vite-Timer-Timer2
            // ENTRA-Nome-Pin
            // il client puo' riprovare finche' non riesce a creare o entrare in una stanza
            while (stanza == null) {
                stringaRicevuta = inDalClient.readLine();
                if (stringaRicevuta == null) { // il client si e' disconnesso
                    // miosocket.close(); non serve ci pensa il finally
                    return;
                }
                System.out.println("Ricevuto: " + stringaRicevuta);

                String[] parti = stringaRicevuta.split("-");
                String risposta;
                switch (parti[0]) {
                    case "CREA":
                        risposta = creaStanza(parti);
                        break;
                    case "ENTRA":
                        risposta = entraStanza(parti);
                        break;
                    default:
                        risposta = "ERRORE-Comando sconosciuto";
                        break;
                }
                // in caso di successo non scrivo niente perche ci penso a farlo insieme a
                // quando creo la sala di attesa
                // in caso di successo stanza e giocatore non sono piu null
                if (risposta.split("-")[0].equals("ERRORE")) {
                    outVersoClient.writeBytes(risposta + "\n");
                }
            }

            // ###### LISTA A TUTTI I GIOCATORI ######

            // !!! SE ARRIVO QUI STANZA E GIOCATORE NON SONO PIU NULL !!!

            // ogni volta che il server riceve un messaggio dal client lo manda a tutti gli
            // altri giocatori della stanza
            // anche al giocatore che lo ha mandato perche per la sala d'attesa deve dirgli
            // i gicotori presenti
            // thread che rimane in ascolto finche la partita non inizia e poi finche non
            // finisce
            // e poi scrive al client i messaggi che arrivano dagli altri giocatori della
            // stanza
            // messaggio per la sala di attesa: SALA
            // DIATTESA-nomegiocatore1;...-numerototalegiocatori
            String nomiGiocatori = "";
            // mutex per evitare che la lista dei giocatori cambi mentre la sto scrivendo
            Server.mutexStanze.lock();
            try {
                for (Giocatore g : stanza.getGiocatoriStanza())
                    nomiGiocatori += g.getNome() + ";"; // .split scarta le stringhe vuote finale che culo

                broadcastMessage("SALA DI ATTESA-" + nomiGiocatori + "-" + stanza.getNumGiocatoriStanza());
                if (stanza.getIsPlaying()) {
                    broadcastMessage("PARTITA AVVIATA-" + nomiGiocatori + "-" + stanza.getPin() + "-"
                            + stanza.getViteIniziali()); // formato: PARTITA
                                                         // AVVIATA-nome1,2,3-pin-vite-numgiocatoripresenti
                    iniziaMano();
                }

                // se il thread legge il messaggio di avvio partita allora mandiamo in broadcast
                // PARTITA AVVIATA a tutti i giocatori
            } finally {
                Server.mutexStanze.unlock();
            }

            while ((stringaRicevuta = inDalClient.readLine()) != null) {
                System.out.println(giocatore.getNome() + " (stanza " + stanza.getPin() + "): " + stringaRicevuta);

                String[] parti = stringaRicevuta.split("-");
                switch (parti[0]) {
                    case "AVVIA":
                        Server.mutexStanze.lock();
                        try {
                            // problema. il client non sa i nomi dei giocatori perche quelli vengono mandati
                            // dai thread, devo ricalcolarli
                            String nomi = "";
                            for (Giocatore g : stanza.getGiocatoriStanza())
                                nomi += g.getNome() + ";";

                            if (stanza.getNumGiocatoriStanza() >= 2) {
                                if (!stanza.getIsPlaying()) {
                                    if (stanza.getGiocatoriStanza().get(0) == giocatore) { // controllo che la avvi solo
                                                                                           // chi l'ha creata o chi sia
                                                                                           // ad indice 0
                                        broadcastMessage("PARTITA AVVIATA-" + nomi + "-" + stanza.getPin() + "-"
                                                + stanza.getViteIniziali()); // formato: PARTITA
                                                                             // AVVIATA-nome1,2,3-pin-vite-numgiocatoripresenti
                                        stanza.setIsPLaying(true);
                                        iniziaMano();
                                    } else {
                                        giocatore.invia("ERRORE-Solo il creatore della stanza la puo' avviare");
                                    }
                                } else {
                                    giocatore.invia("ERRORE-La partita e' gia iniziata");
                                }
                            } else {
                                giocatore.invia("ERRORE-Servono almeno due giocatori");
                            }
                        } finally {
                            Server.mutexStanze.unlock();
                        }

                        // punto 5: controlli e broadcast di PARTITA AVVIATA
                        break;

                    // qui piu' avanti i comandi della partita (TIENI, SCAMBIA, ...)
                    /*
                     * assgnare le carte a tutti i giocatori della stanza
                     * come assegnare:
                     * prendere le carte con indice 0 poi 1 e cosi via dal mazzo. se esce la carta
                     * creatore (per rendere piu difficile il fatto che si trovi) facciamo estrarre
                     * prima un boolean e deve essere true (a caso) poi facciamo estrarre un numero
                     * tra 0 e 10 e deve essere 6 (a caso) e se sono tutte e due giuste allora
                     * lascia la carta al giocatore. altrimenti la carta la scartiamo e la togliamo
                     * dal mazzo
                     * per ogni carta generata controllare se ce gia nell'arraylist delle carte
                     * mazzo, se ce la rigneriamo facciamo questo per il numero di giocatori in
                     * vita, un giocatore è morto quando dentro all'array list di stanza risulta
                     * null. quindi prendiamo l'array e controlliamo quanti sono quelli in
                     * le carte con le quali si gioca le mettiamo nell'arraylist cartemanoattuale,
                     * le aggiungiamo anche all'arraylist cartemazzousate
                     * dall'arraylist mazzo le togliamo invece
                     * per ogni giocatore della stanza:
                     * controllare se e' in vita
                     * inviare in broadcast MANO 1-giocatore1,viteg1;giocatore2,viteg2 e cosi via
                     * ricevere se scambia o tiene (SCAMBIA-giocatore-carta), (TIENE-giocatore)
                     * SE SCAMBIA:
                     * controllare la carta del giocatore al quale viene chiesto lo scambio se ha il
                     * re lo scambio viene bloccato e le carte rimangono cosi
                     * se ha il cavallo chiedere lo scambio al giocatore dopo del cavallo
                     * altrimetni per quualsiasi altra carta:
                     * modificare la carta al giocatore che ha scambiato
                     * modificare la carta al giocatore che ha subito lo scambio
                     * SE NON SCAMBIA:
                     * passare al giocatore successivo
                     * 
                     * se non ci sono piu giocatori la mano è conclusa e quindi tutti scoprono le
                     * carte e facciamo i controlli per chi perde la vita
                     */

                    // ###### COMANDI DELLA PARTITA ######
                    // ogni thread riceve solo le mosse del SUO giocatore: controllo che sia il suo
                    // turno confrontando l'indice del giocatore con l'indice del turno della stanza

                    // SE NON SCAMBIA: passare al giocatore successivo
                    case "TIENI":
                        Server.mutexStanze.lock();
                        try {
                            boolean isClientTurn = giocatore.getIndice() == stanza.getindiceTurnoGiocatore();
                            if (isClientTurn) {
                                broadcastMessage("MOSSA-" + giocatore.getNome() + " tiene la carta");

                                if (giocatore.getIndice() == stanza.getIndiceMazziere()) {
                                    passaTurno(0); // ha tenuto il mazziere: la mano e' finita
                                } else {
                                    passaTurno(stanza.prossimoInVita(giocatore.getIndice()));
                                }
                            } else {
                                giocatore.invia("ERRORE-Non e' il tuo turno");
                            }
                        } finally {
                            Server.mutexStanze.unlock();
                        }
                        break;

                    case "SCAMBIA":
                        Server.mutexStanze.lock();
                        try {
                            boolean isClientTurn = giocatore.getIndice() == stanza.getindiceTurnoGiocatore();
                            // ci basiamo sul fatto che il mazziere deve stare in vita perforza, senno chi
                            // da le carte. l'unico che puo scambiare con il mazzo quindi è il mazziere
                            if (isClientTurn) {
                                // chi e' il giocatore dopo di me (in vita)
                                // se non c'e' nessuno prossimoInVita restituisce il mio stesso indice

                                // a chi tocca dopo questa mossa (0 = la mano e' finita)
                                int prossimoTurno;

                                if (giocatore.getIndice() == stanza.getIndiceMazziere()) {
                                    // non faccio il controllo di chi è quello dopo, scambio con il mazzo perforza
                                    // (anche se ha il cavallo o il re: nessuno gliel'ha chiesto)
                                    scambiaConMazzo();
                                    prossimoTurno = 0; // il mazziere e' l'ultimo: la mano e' finita
                                } else {
                                    int indiceProssimo = stanza.prossimoInVita(giocatore.getIndice());
                                    // non è il mazziere, dobbiamo vedere chi è quello dopo
                                    boolean scambioFinito = false;
                                    prossimoTurno = 0; // il compilatore vuole un valore: lo decide ogni ramo
                                    do {
                                        if (stanza.getGiocatore(indiceProssimo).getCartaGiocatore().getNumero() == 9) {
                                            // gli e' stato chiesto lo scambio: la sua carta si scopre e salta il turno
                                            scopriCarta(stanza.getGiocatore(indiceProssimo));

                                            // prima controllo CHI ha il cavallo, poi salto
                                            if (indiceProssimo == stanza.getIndiceMazziere()) {
                                                // il cavallo ce l'ha il mazziere
                                                // scambia con il mazzo
                                                broadcastMessage("MOSSA-" + stanza.getGiocatore(indiceProssimo).getNome()
                                                        + " (mazziere) ha il cavallo: " + giocatore.getNome() + " scambia con il mazzo");
                                                scambiaConMazzo();
                                                prossimoTurno = 0; // scambio con il mazzo: la mano e' finita
                                                scambioFinito = true;
                                            } else {
                                                // il cavallo ce l'ha un altro: chiedo al giocatore dopo
                                                broadcastMessage("MOSSA-" + stanza.getGiocatore(indiceProssimo).getNome()
                                                        + " ha il cavallo: si chiede al giocatore dopo");
                                                indiceProssimo = stanza.prossimoInVita(indiceProssimo);
                                            }
                                        } else if (stanza.getGiocatore(indiceProssimo).getCartaGiocatore().getNumero() == 10) {
                                            // re: si scopre, scambio bloccato e salta il turno
                                            scopriCarta(stanza.getGiocatore(indiceProssimo));
                                            broadcastMessage("MOSSA-" + stanza.getGiocatore(indiceProssimo).getNome()
                                                    + " ha il re: scambio bloccato");

                                            if (indiceProssimo == stanza.getIndiceMazziere()) {
                                                prossimoTurno = 0; // il re ce l'ha il mazziere: la mano e' finita
                                            } else {
                                                prossimoTurno = stanza.prossimoInVita(indiceProssimo); // tocca a quello dopo il re
                                            }
                                            scambioFinito = true;
                                        } else {
                                            // per qualsiasi altra carta va bene, possiamo scambiare
                                            // carta temporanea e scacmbio carta tra i due giocatori
                                            Giocatore altro = stanza.getGiocatore(indiceProssimo);

                                            // scambio con la carta d'appoggio: sposto solo i riferimenti
                                            Carta temp = giocatore.getCartaGiocatore();
                                            giocatore.setCartaGiocatore(altro.getCartaGiocatore());
                                            altro.setCartaGiocatore(temp);

                                            // la nuova carta la vede solo chi ce l'ha: invia, non broadcast
                                            giocatore.invia("CARTA-" + giocatore.getCartaGiocatore().getNumero() + "-"
                                                    + giocatore.getCartaGiocatore().getSeme());
                                            altro.invia("CARTA-" + temp.getNumero() + "-" + temp.getSeme());

                                            // a tutti solo che c'e' stato lo scambio, senza le carte
                                            broadcastMessage("MOSSA-" + giocatore.getNome() + " scambia la carta con " + altro.getNome());

                                            prossimoTurno = indiceProssimo; // tocca a chi ha subito lo scambio
                                            scambioFinito = true; // esco dal do-while
                                        }

                                    } while (!scambioFinito);
                                }

                                // aggiorno a chi tocca a giocare
                                passaTurno(prossimoTurno);

                            } else {
                                giocatore.invia("ERRORE-Non e' il tuo turno");
                            }
                        } finally {
                            Server.mutexStanze.unlock();
                        }
                        break;

                    default:
                        // invia() e non writeBytes: al mio client possono scrivere anche gli altri
                        // thread
                        giocatore.invia("ERRORE-Comando sconosciuto");
                        break;
                }
            }

            // se arrivo qui il client si e' disconesso

        } catch (Exception e) {
            System.out.println("Errore durante la connessione con il client: " + e.getMessage());
        }
        // eseguito sempre. per exprection, return, semplicemnte lettura di null
        finally {
            try {
                miosocket.close();
            } catch (Exception e2) {
                System.out.println(e2.getMessage());
            }
        }

    }

    // inizio di una mano: mazziere, carte a tutti, MANO in broadcast, primo turno
    // ATTENZIONE: chiamarlo solo quando si ha gia' il lock di Server.mutexStanze
    private void iniziaMano() {
        // 1) mazziere: alla prima mano e' il numero 1 (impostato nel costruttore di Stanza)
        // dalla seconda mano in poi passa al prossimo in vita (prossimoInVita salta gli eliminati)
        if (stanza.getNumeroMano() > 1) {
            stanza.setIndiceMazziere(stanza.prossimoInVita(stanza.getIndiceMazziere()));
        }

        // 2) se le carte rimaste sono poche ricostruisco il mazzo
        stanza.preparaMazzo();

        // 3) una carta a ogni giocatore in vita, presa con pescaCarta (la toglie dal mazzo)
        // e intanto preparo le vite: vite1;vite2;... nell'ordine dei giocatori (0 = eliminato)
        String vite = "";
        for (Giocatore g : stanza.getGiocatoriStanza()) {
            vite += g.getVite() + ";";
            if (!g.isEliminato()) {
                g.setCartaGiocatore(stanza.pescaCarta());
            } else {
                g.setCartaGiocatore(null); // l'eliminato non ha carta
            }
        }

        // 4) a tutti: MANO-numeroMano-indiceMazziere-vite1;vite2;...
        broadcastMessage("MANO-" + stanza.getNumeroMano() + "-" + stanza.getIndiceMazziere() + "-" + vite);

        // 5) a ognuno la sua carta: invia, non broadcast (la vede solo lui)
        for (Giocatore g : stanza.getGiocatoriStanza()) {
            if (!g.isEliminato()) {
                Carta c = g.getCartaGiocatore();
                g.invia("CARTA-" + c.getNumero() + "-" + c.getSeme());
            }
        }

        // 6) comincia il primo in vita dopo il mazziere (il mazziere gioca per ultimo)
        passaTurno(stanza.prossimoInVita(stanza.getIndiceMazziere()));
    }

    // passa il turno al giocatore con questo indice
    // 0 = la mano e' finita: nessuno puo' piu' muovere
    // ATTENZIONE: chiamarlo solo quando si ha gia' il lock di Server.mutexStanze
    private void passaTurno(int indice) {
        stanza.setindiceTurnoGiocatore(indice);
        if (indice == 0) {
            // mano finita: tutti scoprono le carte
            // MANO FINITA-numero,seme;numero,seme;... nell'ordine dei giocatori (x = eliminato)
            String carte = "";
            for (Giocatore g : stanza.getGiocatoriStanza()) {
                if (g.isEliminato()) {
                    carte += "x;";
                } else {
                    carte += g.getCartaGiocatore().getNumero() + "," + g.getCartaGiocatore().getSeme() + ";";
                }
            }
            broadcastMessage("MANO FINITA-" + carte);

            // IDEATORE: chi ce l'ha a fine mano vince la partita (prima delle vite)
            for (Giocatore g : stanza.getGiocatoriStanza()) {
                if (!g.isEliminato() && g.getCartaGiocatore().getSeme().equals("ideatore")) {
                    finePartita(g.getNome() + " ha la carta ideatore e vince la partita");
                    return; // partita finita: niente controllo vite e niente mano successiva
                }
            }

            // chi perde (o guadagna) le vite
            controllaVite();

            // fine partita: conto quanti giocatori sono ancora in vita
            int giocatoriInVita = 0;
            String nomeUltimo = ""; // se ne resta uno solo, e' lui il vincitore
            for (Giocatore g : stanza.getGiocatoriStanza()) {
                if (!g.isEliminato()) {
                    giocatoriInVita++;
                    nomeUltimo = g.getNome();
                }
            }

            if (giocatoriInVita == 1) {
                // ne resta uno: ha vinto
                finePartita(nomeUltimo + " vince la partita");
            } else if (giocatoriInVita == 0) {
                // sono stati eliminati tutti nella stessa mano: pareggio
                finePartita("nessun giocatore in vita, pareggio");
            } else {
                // piu' di uno in vita: si rigioca con una nuova mano
                stanza.setNumeroMano(stanza.getNumeroMano() + 1); // prima il numero, poi iniziaMano sposta il mazziere
                iniziaMano();
            }
        } else {
            // TURNO-indice-secondiAzione: a chi tocca e quanti secondi ha per muovere
            broadcastMessage("TURNO-" + indice + "-" + stanza.getSecondiAzione());
        }
    }

    // la partita e' finita (ideatore, un vincitore o pareggio)
    // manda FINE PARTITA-messaggio a tutti, ferma la partita e toglie la stanza dalla lista
    // ATTENZIONE: chiamarlo solo quando si ha gia' il lock di Server.mutexStanze
    private void finePartita(String messaggio) {
        broadcastMessage("FINE PARTITA-" + messaggio);

        stanza.setIsPLaying(false);
        stanza.setindiceTurnoGiocatore(0); // nessuno puo' piu' muovere

        // tolgo la stanza: nessuno ci puo' piu' entrare e il pin torna libero
        Server.stanze.remove(stanza);
    }

    // fine mano: decide chi perde le vite. le regole si SOMMANO:
    // - regola 4: per ogni numero con 4 carte uguali perdono tutti tranne quei quattro
    // - regola 3: per ogni numero con 3 carte uguali perde il mazziere a prescindere
    // - regola 1: un solo giocatore con la carta piu' bassa -> perde lui
    // - regola 2: due giocatori con la carta piu' bassa -> perde chi ha la carta piu' alta
    // - speciali: non hanno numero, cocacolafake -1 vita, porchetta +1 vita
    // ATTENZIONE: chiamarlo solo quando si ha gia' il lock di Server.mutexStanze
    private void controllaVite() {
        // 1) carte.get(n) = indici dei giocatori in vita che hanno il numero n
        // posizione 0 = carte speciali, posizioni 1..10 = carte normali
        ArrayList<ArrayList<Integer>> carte = new ArrayList<>();
        for (int n = 0; n <= 10; n++) {
            carte.add(new ArrayList<Integer>());
        }
        for (Giocatore g : stanza.getGiocatoriStanza()) {
            if (!g.isEliminato()) {
                carte.get(g.getCartaGiocatore().getNumero()).add(g.getIndice());
            }
        }

        // vite da togliere a ogni giocatore (posizione = indice, la 0 non si usa)
        // prima le conto tutte, poi le tolgo insieme alla fine
        int[] daTogliere = new int[stanza.getGiocatoriStanza().size() + 1];

        // 2) regole 3 e 4: per OGNI numero, non solo il primo trovato
        for (int n = 1; n <= 10; n++) {
            if (carte.get(n).size() == 4) {
                // regola 4: perdono tutti quelli con una carta normale diversa da n
                for (int altro = 1; altro <= 10; altro++) {
                    if (altro != n) {
                        for (int indice : carte.get(altro)) {
                            daTogliere[indice]++;
                        }
                    }
                }
                broadcastMessage("MOSSA-quattro carte uguali (" + n + "): perdono tutti gli altri");
            } else if (carte.get(n).size() == 3) {
                // regola 3: perde il mazziere a prescindere
                daTogliere[stanza.getIndiceMazziere()]++;
                broadcastMessage("MOSSA-tre carte uguali (" + n + "): perde il mazziere");
            }
        }

        // 3) regole 1 e 2: solo sul gruppo della carta piu' bassa (si parte da 1: lo 0 sono le speciali)
        int piuBassa = 0; // 0 = nessuno ha carte normali (tutte speciali)
        for (int n = 1; n <= 10 && piuBassa == 0; n++) {
            if (carte.get(n).size() > 0) {
                piuBassa = n;
            }
        }

        if (piuBassa != 0) {
            if (carte.get(piuBassa).size() == 1) {
                // regola 1: perde chi ha la carta piu' bassa
                for (int indice : carte.get(piuBassa)) {
                    daTogliere[indice]++;
                }
                broadcastMessage("MOSSA-carta piu' bassa (" + piuBassa + "): perde chi ce l'ha");
            } else if (carte.get(piuBassa).size() == 2) {
                // regola 2: perde chi ha la carta piu' alta
                int piuAlta = 0;
                for (int n = 10; n >= 1; n--) {
                    if (carte.get(n).size() > 0) {
                        piuAlta = n;
                        break; // trovata la piu' alta: esco dal for
                    }
                }
                for (int indice : carte.get(piuAlta)) {
                    daTogliere[indice]++;
                }
                broadcastMessage("MOSSA-due carte piu' basse (" + piuBassa + "): perde chi ha la piu' alta (" + piuAlta + ")");
            }
            // 3 o 4 carte piu' basse uguali: gia' gestite al punto 2
        }

        // 4) speciali
        for (int indice : carte.get(0)) {
            String seme = stanza.getGiocatore(indice).getCartaGiocatore().getSeme();
            if (seme.equals("cocacolafake")) {
                daTogliere[indice]++;
            } else if (seme.equals("porchetta")) {
                daTogliere[indice]--; // guadagna una vita
            }
        }

        // 5) applico le vite e dico a tutti cosa e' successo
        String viteGicatori = "";
        for (Giocatore g : stanza.getGiocatoriStanza()) {
            int togliere = daTogliere[g.getIndice()];
            if (g.isEliminato() || togliere == 0) {
                viteGicatori += g.getVite() + ";";
                continue;
            }

            // esempio --1 = +1
            int nuoveVite = g.getVite() - togliere;
            if (nuoveVite > stanza.getViteIniziali()) {
                nuoveVite = stanza.getViteIniziali();
            }

            if (nuoveVite <= 0) {
                nuoveVite = 0;
                g.setEliminato(true);
                broadcastMessage("MOSSA-" + g.getNome() + " e' eliminato");
            }
            g.setVite(nuoveVite);

            viteGicatori += nuoveVite + ";";
        }

        broadcastMessage("FINE MANO-" + viteGicatori);
    }

    // la carta di g la vedono tutti: SCOPERTA-indice-numero-seme
    // si usa quando a g viene chiesto lo scambio e ha il cavallo o il re
    private void scopriCarta(Giocatore g) {
        Carta c = g.getCartaGiocatore();
        broadcastMessage("SCOPERTA-" + g.getIndice() + "-" + c.getNumero() + "-" + c.getSeme());
    }

    // il giocatore di questo thread butta la sua carta e prende la prima del mazzo
    // - se esce il cavallo (9) si scarta e si pesca ancora
    // - se esce il re (10) lo scambio e' respinto: il giocatore tiene la sua carta
    // fa SOLO lo scambio: il passaggio di turno o la fine mano li decide chi lo chiama
    // il mazzo non puo' essere vuoto: lo controlla preparaMazzo() prima della mano
    // ATTENZIONE: chiamarlo solo quando si ha gia' il lock di Server.mutexStanze
    private void scambiaConMazzo() {
        Carta nuova = stanza.pescaCarta(); // pescaCarta la toglie dal mazzo

        // cavallo: scartato (e' gia' fuori dal mazzo), si pesca ancora
        while (nuova.getNumero() == 9) {
            broadcastMessage("MOSSA-dal mazzo e' uscito un cavallo: si pesca ancora");
            nuova = stanza.pescaCarta();
        }

        if (nuova.getNumero() == 10) {
            // re: scambio respinto, niente set e niente CARTA (la carta resta quella di prima)
            broadcastMessage("MOSSA-dal mazzo e' uscito il re: scambio respinto, " + giocatore.getNome()
                    + " tiene la sua carta");
        } else {
            giocatore.setCartaGiocatore(nuova);

            // la nuova carta la vede solo lui: invia, non broadcast
            giocatore.invia("CARTA-" + nuova.getNumero() + "-" + nuova.getSeme());
            broadcastMessage("MOSSA-" + giocatore.getNome() + " scambia con il mazzo");
        }
    }

    // manda un messaggio a tutti i giocatori della stanza ma devo escludere, per la
    // partita, il giocatore che ha mandato il messaggio (perche' lui lo sa gia') e
    // al giocatore che tocca muovere gli devo mandare un altro messaggio che dica
    // che deve muovere lui
    private void broadcastMessage(String message) {
        Server.mutexStanze.lock();
        try {
            for (Giocatore g : stanza.getGiocatoriStanza())
                g.invia(message);
        } finally {
            Server.mutexStanze.unlock();
        }
    }

    // cerca la stanza con quel pin, null se non esiste
    // ATTENZIONE: chiamarlo solo quando si ha gia' il lock di Server.mutexStanze
    private Stanza cercaStanza(int pin) {
        for (Stanza s : Server.stanze) {
            if (s.getPin() == pin) {
                return s;
            }
        }
        return null;
    }

    // CREA-Nome-Pin-MaxGiocatori-Vite-SecondiAzione
    // (prima c'era anche -SecondiKick: tolto per ora, quindi le parti sono 6 e non 7)
    private String creaStanza(String[] parti) {
        if (parti.length != 6) {
            return "ERRORE-Formato CREA non valido";
        }
        String nome = parti[1];
        int pin, maxGiocatori, vite, secondiAzione /* , secondiKick */;
        try {
            pin = Integer.parseInt(parti[2]);
            maxGiocatori = Integer.parseInt(parti[3]);
            vite = Integer.parseInt(parti[4]);
            secondiAzione = Integer.parseInt(parti[5]);
            // secondiKick = Integer.parseInt(parti[6]);
        } catch (NumberFormatException e) {
            return "ERRORE-Pin giocatori vite e secondi devono essere numeri";
        }

        Server.mutexStanze.lock();
        try {
            if (cercaStanza(pin) != null) {
                return "ERRORE-Esiste gia una stanza con questo pin";
            }
            // attenzione all'ordine: il costruttore vuole (pin, vite, maxGiocatori, ...)
            Stanza nuova = new Stanza(pin, vite, maxGiocatori, secondiAzione /* , secondiKick */);
            // il creatore e' il primo giocatore, la carta arriva quando si distribuisce
            Giocatore creatore = new Giocatore(nome, 1, vite, outVersoClient, null);
            nuova.getGiocatoriStanza().add(creatore);
            Server.stanze.add(nuova);

            stanza = nuova;
            giocatore = creatore;
            System.out.println(nome + " ha creato la stanza " + pin);
            // giocatore.invia("OK-Stanza creata"); // mandato mentre ho ancora mutexStanze
            return "OK-Stanza creata";
        } finally {
            Server.mutexStanze.unlock(); // eseguito sempre, anche dopo i return
        }
    }

    // ENTRA-Nome-Pin
    private String entraStanza(String[] parti) {
        if (parti.length != 3) {
            return "ERRORE-Formato ENTRA non valido";
        }
        String nome = parti[1];
        int pin;
        try {
            pin = Integer.parseInt(parti[2]);
        } catch (NumberFormatException e) {
            return "ERRORE-Il pin deve essere un numero";
        }

        Server.mutexStanze.lock();
        try {
            Stanza s = cercaStanza(pin);
            if (s == null) {
                return "ERRORE-Non esiste nessuna stanza con questo pin";
            }
            if (s.getIsPlaying()) {
                return "ERRORE-La partita e gia iniziata";
            }
            if (s.getNumGiocatoriStanza() >= s.getMaxNumGiocatori()) {
                return "ERRORE-La stanza e piena";
            }
            for (Giocatore g : s.getGiocatoriStanza()) {
                // Mario e mario contano come lo stesso nome
                if (g.getNome().equalsIgnoreCase(nome)) {
                    return "ERRORE-Nome gia usato in questa stanza";
                }
            }
            // il nuovo giocatore va in fondo: indice = numero giocatori + 1
            Giocatore nuovo = new Giocatore(nome, s.getGiocatoriStanza().size() + 1, s.getViteIniziali(),
                    outVersoClient, null);
            s.getGiocatoriStanza().add(nuovo); // lo aggiungo all'array list

            stanza = s;
            giocatore = nuovo;
            System.out.println(nome + " e entrato nella stanza " + pin);
            // se il numero di giocatori della stanza attualmente è uguale al numero massimo
            // di giocatori allora inizio la partita
            if (stanza.getNumGiocatoriStanza() == stanza.getMaxNumGiocatori())
                stanza.setIsPLaying(true);
            // giocatore.invia("OK-Sei entrato nella stanza");
            return "OK-Sei entrato nella stanza";
        } finally {
            Server.mutexStanze.unlock(); // eseguito sempre, anche dopo i return
        }
    }
}
