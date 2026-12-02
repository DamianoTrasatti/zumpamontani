import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.net.Socket;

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
                if (stanza.getIsPlaying())
                    broadcastMessage(
                            "PARTITA AVVIATA-" + nomiGiocatori + "-" + stanza.getPin() + "-" + stanza.getViteIniziali()); // formato: PARTITA
                // AVVIATA-nome1,2,3-pin-vite-numgiocatoripresenti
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
                                    if (stanza.getGiocatoriStanza().get(0) == giocatore) { // controllo che la avvi solo chi l'ha creata o chi sia ad indice 0
                                        broadcastMessage("PARTITA AVVIATA-" + nomi + "-" + stanza.getPin() + "-" + stanza.getViteIniziali()); // formato: PARTITA AVVIATA-nome1,2,3-pin-vite-numgiocatoripresenti
                                        stanza.setIsPLaying(true);
                                        /* 
                                        assgnare le carte a tutti i giocatori della stanza
                                        come assegnare:
                                            prendere le carte con indice 0 poi 1 e cosi via dal mazzo. se esce la carta creatore (per rendere piu difficile il fatto che si trovi) facciamo estrarre prima un boolean e deve essere true (a caso) poi facciamo estrarre un numero tra 0 e 10 e deve essere 6 (a caso) e se sono tutte e due giuste allora lascia la carta al giocatore. altrimenti la carta la scartiamo e la togliamo dal mazzo
                                            per ogni carta generata controllare se ce gia nell'arraylist delle carte mazzo, se ce la rigneriamo facciamo questo per il numero di giocatori in vita, un giocatore è morto quando dentro all'array list di stanza risulta null. quindi prendiamo l'array e controlliamo quanti sono quelli in
                                            le carte con le quali si gioca le mettiamo nell'arraylist cartemanoattuale, le aggiungiamo anche all'arraylist cartemazzousate
                                            dall'arraylist mazzo le togliamo invece
                                        per ogni giocatore della stanza:
                                            controllare se e' in vita
                                            inviare in broadcast MANO 1-giocatore1,viteg1;giocatore2,viteg2 e cosi via
                                            ricevere se scambia o tiene (SCAMBIA-giocatore-carta), (TIENE-giocatore)
                                            SE SCAMBIA:
                                                controllare la carta del giocatore al quale viene chiesto lo scambio se ha il re lo scambio viene bloccato e le carte rimangono cosi
                                                se ha il cavallo chiedere lo scambio al giocatore dopo del cavallo
                                                altrimetni per quualsiasi altra carta:
                                                    modificare la carta al giocatore che ha scambiato
                                                    modificare la carta al giocatore che ha subito lo scambio
                                            SE NON SCAMBIA:
                                                passare al giocatore successivo

                                            se non ci sono piu giocatori la mano è conclusa e quindi tutti scoprono le carte e facciamo i controlli per chi perde la vita
                                        */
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

                    default:
                        // invia() e non writeBytes: al mio client possono scrivere anche gli altri thread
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

    // CREA-Nome-Pin-MaxGiocatori-Vite-SecondiAzione-SecondiKick
    private String creaStanza(String[] parti) {
        if (parti.length != 7) {
            return "ERRORE-Formato CREA non valido";
        }
        String nome = parti[1];
        int pin, maxGiocatori, vite, secondiAzione, secondiKick;
        try {
            pin = Integer.parseInt(parti[2]);
            maxGiocatori = Integer.parseInt(parti[3]);
            vite = Integer.parseInt(parti[4]);
            secondiAzione = Integer.parseInt(parti[5]);
            secondiKick = Integer.parseInt(parti[6]);
        } catch (NumberFormatException e) {
            return "ERRORE-Pin giocatori vite e secondi devono essere numeri";
        }

        Server.mutexStanze.lock();
        try {
            if (cercaStanza(pin) != null) {
                return "ERRORE-Esiste gia una stanza con questo pin";
            }
            // attenzione all'ordine: il costruttore vuole (pin, vite, maxGiocatori, ...)
            Stanza nuova = new Stanza(pin, vite, maxGiocatori, secondiAzione, secondiKick);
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
