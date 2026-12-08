import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.net.*;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;

public class Client {
	// ###### ATTRIUTI SOCKET #######
	String nomeServer = "localhost";
	int portaServer = 6789;
	Socket miosocket;
	BufferedReader tastiera;
	String stringaUtente;
	String stringaRicevutaDalServer;
	DataOutputStream outVersoServer;
	BufferedReader inDalServer;

	// ###### ATTRIBUTI PER MESSAGGIO SOCKET ######
	int viteSelezionate = 0;

	// ###### ATTRIBUTI PANNELLO + JFRAME (prima parte [scelta entra o crea stanza])
	// ATTRIBUTI PANNELLO INIZIALE entra/crea
	JFrame finestra;
	JPanel leftPanel;
	JPanel rightPanel;
	JSplitPane splitPane;
	JTextField insertNomeCrea, insertPinCrea, insertMaxGiocatoriCrea, insertSecondiAzioneCrea /* , insertSecondiKickCrea */;
	JTextField insertNomeEntra, insertPinEntra;
	JButton btnVite1, btnVite2, btnVite3, btnVite4, btnVite5;

	// ATTRIBUTI PANNELLO sala di attesa
	JTextArea areaGiocatori;
	// titolo della sala d'attesa: cambia testo se sono il creatore o no
	JLabel labelAttesa;

	// ATTRIBUTI PANNELLO tavolo da gioco

	// ###### ATTRIBTI GIOCATORE #####
	boolean creatore = false;
	String nomeInviato;

	// ###### ATTRIBUTI STANZA DI ATTESA ######
	// attributo (non variabile locale) cosi' si puo' attivare anche dopo:
	// a ogni SALA DI ATTESA il client ricalcola chi e' il creatore (il primo della lista)
	JButton btnAvviaPartita;

	// ###### ATTRIBUTI TAVOLO ###### 
	TavoloGioco tavoloDaGioco;

	public Socket connetti() {
		System.out.println("2 UN CLIENT partito in esecuzione");
		try {
			tastiera = new BufferedReader(new InputStreamReader(System.in));
			miosocket = new Socket(nomeServer, portaServer);
			outVersoServer = new DataOutputStream(miosocket.getOutputStream());
			inDalServer = new BufferedReader(new InputStreamReader(miosocket.getInputStream()));
		} catch (UnknownHostException e) {
			System.out.println("HOST sconosciuto");
		} catch (Exception e) {
			System.out.println(e.getMessage());
			System.out.println("Errore durante la connessione");
			System.exit(1);
		}
		return miosocket;
	}

	public void creaInterfacciaCliente() {
		try {
			finestra = new JFrame("Zompa Montani client - Entra o Crea stanza");
			finestra.setSize(1000, 800);
			finestra.setLocationRelativeTo(null); // al centro dello schermo (dopo setSize)
			finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

			// Configurazione pannello sinistro con layout nullo per usare setBounds
			leftPanel = new JPanel();
			leftPanel.setLayout(null);
			leftPanel.setBackground(Color.decode("#1C6634"));

			// --- NOME GIOCATORE (SINISTRA) ---
			JLabel labelNomeSx = new JLabel("Nome Giocatore:");
			labelNomeSx.setFont(new Font("Arial", Font.PLAIN, 18));
			labelNomeSx.setForeground(Color.WHITE);
			labelNomeSx.setBounds(50, 90, 250, 30);
			leftPanel.add(labelNomeSx);

			insertNomeCrea = new JTextField();
			insertNomeCrea.setFont(new Font("Arial", Font.PLAIN, 16));
			insertNomeCrea.setBounds(50, 120, 250, 32);
			leftPanel.add(insertNomeCrea);

			// Titolo principale sinistro (stessa altezza e grandezza del titolo di destra)
			JLabel labelCreaPartita = new JLabel("CREA UNA STANZA");
			labelCreaPartita.setFont(new Font("Arial", Font.BOLD | Font.ITALIC, 32));
			labelCreaPartita.setForeground(Color.WHITE);
			labelCreaPartita.setBounds(50, 25, 420, 45);
			leftPanel.add(labelCreaPartita);

			// --- 1. CREA PIN ---
			JLabel labelCreaPin = new JLabel("Crea PIN:");
			labelCreaPin.setFont(new Font("Arial", Font.PLAIN, 18));
			labelCreaPin.setForeground(Color.WHITE);
			labelCreaPin.setBounds(50, 170, 250, 30);
			leftPanel.add(labelCreaPin);

			insertPinCrea = new JTextField();
			insertPinCrea.setFont(new Font("Arial", Font.PLAIN, 16));
			insertPinCrea.setBounds(50, 200, 250, 32);
			leftPanel.add(insertPinCrea);

			// --- 2. SELEZIONA NUMERO VITE ---
			JLabel labelVite = new JLabel("Seleziona numero vite per giocatore:");
			labelVite.setFont(new Font("Arial", Font.PLAIN, 18));
			labelVite.setForeground(Color.WHITE);
			labelVite.setBounds(50, 250, 400, 30);
			leftPanel.add(labelVite);

			int xInizialeBf = 50;
			int larghezzaBottone = 50;
			int spazioTraBottoni = 10;
			int step = larghezzaBottone + spazioTraBottoni; // 60 pixel di incremento per ogni bottone

			btnVite1 = new JButton("1");
			btnVite1.setBounds(xInizialeBf + 0 * step, 285, larghezzaBottone, 40);
			btnVite1.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					viteSelezionate = 1;
					btnVite1.setBackground(Color.ORANGE);
					setBottoniBianchi(1);
				}
			});
			leftPanel.add(btnVite1);

			btnVite2 = new JButton("2");
			btnVite2.setBounds(xInizialeBf + 1 * step, 285, larghezzaBottone, 40);
			btnVite2.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					viteSelezionate = 2;
					btnVite2.setBackground(Color.ORANGE);
					setBottoniBianchi(2);
				}
			});
			leftPanel.add(btnVite2);

			btnVite3 = new JButton("3");
			btnVite3.setBounds(xInizialeBf + 2 * step, 285, larghezzaBottone, 40);
			btnVite3.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					viteSelezionate = 3;
					btnVite3.setBackground(Color.ORANGE);
					setBottoniBianchi(3);
				}
			});
			leftPanel.add(btnVite3);

			btnVite4 = new JButton("4");
			btnVite4.setBounds(xInizialeBf + 3 * step, 285, larghezzaBottone, 40);
			btnVite4.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					viteSelezionate = 4;
					btnVite4.setBackground(Color.ORANGE);
					setBottoniBianchi(4);
				}
			});
			leftPanel.add(btnVite4);

			btnVite5 = new JButton("5");
			btnVite5.setBounds(xInizialeBf + 4 * step, 285, larghezzaBottone, 40);
			btnVite5.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					viteSelezionate = 5;
					btnVite5.setBackground(Color.ORANGE);
					setBottoniBianchi(5);
				}
			});
			leftPanel.add(btnVite5);

			// --- 3. MASSIMO NUMERO GIOCATORI ---
			JLabel labelMaxGiocatori = new JLabel("Massimo numero giocatori:");
			labelMaxGiocatori.setFont(new Font("Arial", Font.PLAIN, 18));
			labelMaxGiocatori.setForeground(Color.WHITE);
			labelMaxGiocatori.setBounds(50, 350, 400, 30);
			leftPanel.add(labelMaxGiocatori);

			insertMaxGiocatoriCrea = new JTextField();
			insertMaxGiocatoriCrea.setFont(new Font("Arial", Font.PLAIN, 16));
			insertMaxGiocatoriCrea.setBounds(50, 380, 250, 32);
			leftPanel.add(insertMaxGiocatoriCrea);

			// --- 4. SECONDI AZIONE ---
			JLabel labelSecondiAzione = new JLabel("Secondi azione:");
			labelSecondiAzione.setFont(new Font("Arial", Font.PLAIN, 18));
			labelSecondiAzione.setForeground(Color.WHITE);
			labelSecondiAzione.setBounds(50, 430, 400, 30);
			leftPanel.add(labelSecondiAzione);

			insertSecondiAzioneCrea = new JTextField();
			insertSecondiAzioneCrea.setFont(new Font("Arial", Font.PLAIN, 16));
			insertSecondiAzioneCrea.setBounds(50, 460, 250, 32);
			leftPanel.add(insertSecondiAzioneCrea);

			// secondi kick TOLTI per ora: si usa solo il timer azione
			// JLabel labelSecondiKick = new JLabel("Secondi kick:");
			// labelSecondiKick.setFont(new Font("Arial", Font.PLAIN, 18));
			// labelSecondiKick.setForeground(Color.WHITE);
			// labelSecondiKick.setBounds(240, 440, 180, 30);
			// leftPanel.add(labelSecondiKick);
			//
			// insertSecondiKickCrea = new JTextField();
			// insertSecondiKickCrea.setBounds(240, 475, 160, 30);
			// leftPanel.add(insertSecondiKickCrea);

			JButton inviaCreaStanza = new JButton("CREA LA STANZA");
			inviaCreaStanza.setFont(new Font("Arial", Font.BOLD, 18));
			inviaCreaStanza.setBounds(50, 530, 250, 45);
			inviaCreaStanza.setBackground(Color.ORANGE);
			inviaCreaStanza.addActionListener(e -> {
				String nome = insertNomeCrea.getText().trim();
				String pin = insertPinCrea.getText().trim();
				String maxGiocatori = insertMaxGiocatoriCrea.getText().trim();
				String secondiAzione = insertSecondiAzioneCrea.getText().trim();
				// String secondiKick = insertSecondiKickCrea.getText().trim();

				if (nome.isEmpty() || pin.isEmpty() || maxGiocatori.isEmpty() || secondiAzione.isEmpty()
						/* || secondiKick.isEmpty() */) {
					JOptionPane.showMessageDialog(finestra, "Compila tutti i campi");
					return;
				}
				if (viteSelezionate == 0) {
					JOptionPane.showMessageDialog(finestra, "Scegli il numero di vite");
					return;
				}
				if (nome.contains("-")) {
					JOptionPane.showMessageDialog(finestra, "Il nome non può contenere '-'");
					return;
				}
				if (nome.contains(";")) {
					JOptionPane.showMessageDialog(finestra, "Il nome non può contenere ';'");
					return;
				}
				if (!isNum(pin) || !isNum(maxGiocatori) || !isNum(secondiAzione) /* || !isNum(secondiKick) */) {
					JOptionPane.showMessageDialog(finestra, "PIN, giocatori e secondi devono essere numeri");
					return;
				}
				int maxG = Integer.parseInt(maxGiocatori);
				if (maxG < 2 || maxG > 30) {
					JOptionPane.showMessageDialog(finestra, "I giocatori devono essere da 2 a 30");
					return;
				}
				// almeno 5 secondi per muovere, senno' non si fa in tempo
				int secAzione = Integer.parseInt(secondiAzione);
				if (secAzione < 5) {
					JOptionPane.showMessageDialog(finestra, "I secondi per l'azione devono essere almeno 5");
					return;
				}

				nomeInviato = nome;
				// stesso ordine che si aspetta il server:
				// CREA-Nome-Pin-MaxGiocatori-Vite-SecondiAzione (secondi kick tolti per ora)
				inviaAlServer("CREA-" + nome + "-" + pin + "-" + maxGiocatori + "-" + viteSelezionate + "-"
						+ secondiAzione /* + "-" + secondiKick */);
			});
			leftPanel.add(inviaCreaStanza);

			// --- CONFIGURAZIONE PANNELLO DESTRO (ENTRA IN UNA STANZA) ---
			rightPanel = new JPanel();
			rightPanel.setLayout(null); // Impostato a null per usare setBounds come a sinistra
			rightPanel.setBackground(Color.decode("#1C6634"));

			// Titolo principale Destro
			JLabel labelEntraPartita = new JLabel("ENTRA IN UNA STANZA");
			labelEntraPartita.setFont(new Font("Arial", Font.BOLD | Font.ITALIC, 32));
			labelEntraPartita.setForeground(Color.WHITE);
			labelEntraPartita.setBounds(50, 25, 420, 45); // stessa altezza del titolo di sinistra
			rightPanel.add(labelEntraPartita);

			// Nome Giocatore (Destra)
			JLabel labelNomeDx = new JLabel("Nome Giocatore:");
			labelNomeDx.setFont(new Font("Arial", Font.PLAIN, 18));
			labelNomeDx.setForeground(Color.WHITE);
			labelNomeDx.setBounds(50, 90, 250, 30);
			rightPanel.add(labelNomeDx);

			insertNomeEntra = new JTextField(); // Assicurati che sia dichiarata come variabile di classe
			insertNomeEntra.setFont(new Font("Arial", Font.PLAIN, 16));
			insertNomeEntra.setBounds(50, 120, 250, 32);
			rightPanel.add(insertNomeEntra);

			// PIN (Destra)
			JLabel labelPinDx = new JLabel("Inserisci PIN Stanza:");
			labelPinDx.setFont(new Font("Arial", Font.PLAIN, 18));
			labelPinDx.setForeground(Color.WHITE);
			labelPinDx.setBounds(50, 170, 250, 30);
			rightPanel.add(labelPinDx);

			insertPinEntra = new JTextField(); // Assicurati che sia dichiarata come variabile di classe
			insertPinEntra.setFont(new Font("Arial", Font.PLAIN, 16));
			insertPinEntra.setBounds(50, 200, 250, 32);
			rightPanel.add(insertPinEntra);

			// Bottone Entra nella Stanza
			JButton inviaEntraStanza = new JButton("ENTRA NELLA STANZA");
			inviaEntraStanza.setFont(new Font("Arial", Font.BOLD, 18));
			inviaEntraStanza.setBounds(50, 260, 250, 45);
			inviaEntraStanza.setBackground(Color.ORANGE);
			inviaEntraStanza.addActionListener(e -> {
				String nome = insertNomeEntra.getText().trim();
				String pin = insertPinEntra.getText().trim();

				if (nome.isEmpty() || pin.isEmpty()) {
					JOptionPane.showMessageDialog(finestra, "Compila tutti i campi");
					return;
				}
				if (nome.contains("-")) {
					JOptionPane.showMessageDialog(finestra, "Il nome non può contenere '-'");
					return;
				}
				if (!isNum(pin)) {
					JOptionPane.showMessageDialog(finestra, "Il PIN deve essere un numero");
					return;
				}

				nomeInviato = nome;
				inviaAlServer("ENTRA-" + nome + "-" + pin);
			});
			rightPanel.add(inviaEntraStanza);

			// Creazione del JSplitPane diviso orizzontalmente
			splitPane = new JSplitPane(
					JSplitPane.HORIZONTAL_SPLIT,
					leftPanel,
					rightPanel);
			splitPane.setDividerLocation(500);
			splitPane.setDividerSize(3);

			setBottoniBianchi(0);
			finestra.add(splitPane);
			finestra.setVisible(true);
		} catch (Exception e) {
			System.out.println(e.getMessage());
			System.out.println("Errore durante la comunicazione col server");
			System.exit(1);
		}
	}

	// ###### SECONDA PARTE: STANZA DI ATTESA ######
	public void creaStanzaDiAttesa() {
		finestra = new JFrame("Zompa Montani client - Stanza di attesa");
		finestra.setSize(1000, 800);
		finestra.setLocationRelativeTo(null); // al centro dello schermo (dopo setSize)
		finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		JPanel pannelloAttesa = new JPanel();
		pannelloAttesa.setLayout(null);
		pannelloAttesa.setBackground(Color.decode("#1C6634"));

		// titolo: il testo giusto (creatore o no) lo mette scriviListaGiocatori
		labelAttesa = new JLabel("Sala d'attesa");
		labelAttesa.setFont(new Font("Arial", Font.BOLD, 28));
		labelAttesa.setForeground(Color.WHITE);
		labelAttesa.setBounds(50, 40, 900, 50);
		pannelloAttesa.add(labelAttesa);

		areaGiocatori = new JTextArea();
		areaGiocatori.setEditable(false); // l'utente non ci scrive
		areaGiocatori.setFont(new Font("Arial", Font.PLAIN, 20)); // nomi grandi, si leggono bene
		areaGiocatori.setBounds(50, 110, 450, 450);
		pannelloAttesa.add(areaGiocatori);

		// bottone AVVIA PARTITA: lo vedono tutti, ma e' attivo solo per il creatore
		// (testo e colore giusti li mette scriviListaGiocatori)
		btnAvviaPartita = new JButton("AVVIA PARTITA");
		btnAvviaPartita.setFont(new Font("Arial", Font.BOLD, 20));
		btnAvviaPartita.setBounds(50, 590, 450, 55); // largo quanto la lista: il testo ci sta tutto
		btnAvviaPartita.setBackground(Color.ORANGE);
		btnAvviaPartita.setEnabled(creatore); // true -> cliccabile, false -> grigio e non cliccabile
		btnAvviaPartita.addActionListener(e -> {
			try {
				// solo invio, NON chiamo inviaAlServer: quello poi resta fermo ad aspettare
				// la risposta (riceviStato) e bloccherebbe la finestra.
				// la risposta (PARTITA AVVIATA o ERRORE) la legge il thread di ascolto
				outVersoServer.writeBytes("AVVIA" + "\n");
				System.out.println("Inviato al server: AVVIA");
				btnAvviaPartita.setEnabled(false); // evita di premerlo due volte
			} catch (Exception ex) {
				System.out.println("Errore: " + ex.getMessage());
			}
		});
		pannelloAttesa.add(btnAvviaPartita);

		finestra.add(pannelloAttesa);
		finestra.setVisible(true); // SENZA QUESTO la finestra non appare e il programma termina
	}

	// ###### METODI AUSILIO MESSAGGIO SOCKET ######

	// inviare i dati al server
	public void inviaAlServer(String testo) {
		try {
			// niente toUpperCase: il comando (CREA/ENTRA) e' gia' maiuscolo, il nome resta
			// come l'ha scritto l'utente
			outVersoServer.writeBytes(testo + "\n");
			System.out.println("Inviato al server: " + testo);
			riceviStato(); // aspetto la risposta (ERRORE oppure SALA DI ATTESA)
		} catch (Exception e) {
			System.out.println("Errore: " + e.getMessage());
		}
	}

	// manda una mossa della partita (TIENI / SCAMBIA) e basta: NON chiama riceviStato()
	// la risposta del server (MOSSA, CARTA, TURNO...) la legge il thread di ascolto;
	// se leggessi anche qui, i due readLine si ruberebbero i messaggi a vicenda
	public void inviaMossa(String mossa) {
		try {
			outVersoServer.writeBytes(mossa + "\n");
			System.out.println("Inviato al server: " + mossa);
		} catch (Exception e) {
			System.out.println("Errore: " + e.getMessage());
		}
	}

	// ricevere dati dal server
	public void riceviStato() {
		try {
			stringaRicevutaDalServer = inDalServer.readLine();
			System.out.println("in dal server: " + stringaRicevutaDalServer);
			String[] p = stringaRicevutaDalServer.split("-");
			String comando = p[0];
			String messaggio = p[1];
			if (comando.equals("ERRORE")) {
				// il socket resta aperto: mostro l'errore e l'utente corregge e riprova
				JOptionPane.showMessageDialog(finestra, messaggio, "Errore", JOptionPane.ERROR_MESSAGE);
			} else if (comando.equals("SALA DI ATTESA")) {
				finestra.dispose(); // chiude la finestra di scelta
				creaStanzaDiAttesa();
				scriviListaGiocatori(p[1].split(";"));
				avviaAscolto();
			} // non puo mai arrivare partita avviata, per arrivare partita avviata prima deve arrivare perforza sala di attesa
			else {
				JOptionPane.showMessageDialog(finestra, "Risposta sconosciuta dal server: " + stringaRicevutaDalServer,
						"Errore", JOptionPane.ERROR_MESSAGE);
			}

			// PARTITA AVVIATA e tutti i messaggi della partita li legge il thread di ascolto (avviaAscolto)

		} catch (Exception e) {
			System.out.println(e.getMessage());
			System.out.println("Errore durante la comunicazione col server");
			System.exit(1);
		}
	}

	// thread di ascolto: legge tutti i messaggi del server, dalla sala d'attesa alla fine della partita,
	// e per ognuno chiama il metodo giusto (della sala d'attesa o del tavolo)
	public void avviaAscolto() {
		Thread ascoltatore = new Thread(new Runnable() {

			@Override
			public void run() {
				// questo codice gira NEL NUOVO THREAD
				try {
					String riga;

					// 3) ciclo di ascolto: readLine si blocca finché non arriva una riga
					// (blocca SOLO questo thread, la finestra resta libera)
					while ((riga = inDalServer.readLine()) != null) {

						System.out.println("In dal server: " + riga);
						String[] p = riga.split("-"); // "SALA DI ATTESA" | "Mario;Luigi;" | "2"

						switch (p[0]) {
							case "SALA DI ATTESA":
								String[] nomi = p[1].split(";"); // {"Mario", "Luigi"}
								// il testo lo aggiorniamo qua (so troppo forte)
								scriviListaGiocatori(nomi);
								break;

							case "PARTITA AVVIATA":
								finestra.dispose();
								// PARTITA AVVIATA-nomi-pin-vite-secondiAzione
								tavoloDaGioco = new TavoloGioco(Client.this, nomeInviato, p[1].split(";"), p[2], p[3], p[4]); // nome del client, nomi di tutti, pin, vite iniziali, secondi azione
								break; // esco solo dallo switch: il thread continua ad ascoltare i messaggi della partita

							case "ERRORE":
								btnAvviaPartita.setEnabled(creatore); // riaccendo AVVIA se sono il creatore (l'avevo spento al clic)
								String messaggioErroreServer = p[1];
								JOptionPane.showMessageDialog(finestra, messaggioErroreServer, "Errore",
										JOptionPane.ERROR_MESSAGE);
								break;

							// ###### MESSAGGI DELLA PARTITA ######

							// inizio di ogni mano, a tutti
							// MANO-numeroMano-indiceMazziere-vite1;vite2;...
							// es. "MANO-2-3-2;0;1;3;" -> mano 2, mazziere il giocatore 3, vite (0 = eliminato)
							case "MANO":
								// numero mano, indice mazziere, vite di tutti
								tavoloDaGioco.nuovaMano(p[1], p[2], p[3].split(";"));
								break;

							// la mia carta, solo a me (distribuzione, scambio, scambio col mazzo)
							// CARTA-numero-seme (le speciali hanno numero 0)
							// es. "CARTA-7-Coppe" oppure "CARTA-0-porchetta"
							case "CARTA":
								// numero e seme della mia carta
								tavoloDaGioco.nuovaCarta(p[1], p[2]);
								break;

							// a chi tocca muovere, a tutti (i secondi il tavolo li ha da PARTITA AVVIATA)
							// TURNO-indice
							// es. "TURNO-3" -> tocca al giocatore 3 (se sono io attivo i bottoni)
							case "TURNO":
								tavoloDaGioco.nuovoTurno(p[1]);
								break;

							// cosa e' successo, a tutti (per la cronaca)
							// MOSSA-testo
							// es. "MOSSA-Mario scambia la carta con Luigi"
							case "MOSSA":
								// una riga in piu' nella cronaca
								tavoloDaGioco.aggiungiCronaca(p[1]);
								break;

							// carta girata di chi ha il cavallo o il re quando gli chiedono lo scambio, a tutti
							// SCOPERTA-indice-numero-seme
							// es. "SCOPERTA-4-9-Bastoni" -> il giocatore 4 ha il cavallo di bastoni
							case "SCOPERTA":
								// indice del giocatore, numero e seme della sua carta
								tavoloDaGioco.cartaScoperta(p[1], p[2], p[3]);
								break;

							// fine mano: tutte le carte scoperte, a tutti (x = eliminato)
							// MANO FINITA-numero,seme;numero,seme;...
							// es. "MANO FINITA-5,Coppe;x;0,porchetta;10,Spade;"
							case "MANO FINITA":
								// tutte le carte, una per giocatore
								tavoloDaGioco.manoFinita(p[1].split(";"));

								// lascio le carte scoperte visibili per qualche secondo:
								// dorme SOLO questo thread di ascolto (la finestra resta libera)
								// i messaggi dopo (FINE MANO, MANO...) aspettano nel socket, non si perdono
								break;

							// vite dopo il controllo di fine mano, a tutti (0 = eliminato)
							// FINE MANO-vite1;vite2;...
							// es. "FINE MANO-2;0;1;3;"
							case "FINE MANO":
								// vite di tutti dopo il controllo di fine mano
								tavoloDaGioco.fineMano(p[1].split(";"));
								break;

							// partita finita (ideatore, vincitore o pareggio), a tutti
							// FINE PARTITA-testo
							// es. "FINE PARTITA-Mario vince la partita"
							// un giocatore non ha mosso in tempo e ha perso una vita, a tutti
							// TEMPO SCADUTO-indice
							// es. "TEMPO SCADUTO-2" -> il giocatore 2 ha una vita in meno
							case "TEMPO SCADUTO":
								tavoloDaGioco.tempoScaduto(p[1]);
								break;

							// a fine mano, se la partita continua: chi e' il nuovo mazziere, a tutti
							// PROSSIMO MAZZIERE-indice
							// es. "PROSSIMO MAZZIERE-2" -> se sono il giocatore 2 vedo il bottone "Dai le carte"
							case "PROSSIMO MAZZIERE":
								tavoloDaGioco.prossimoMazziere(p[1]);
								break;

							case "FINE PARTITA":
								// chiudo il tavolo e apro la finestra con il risultato (vincitore o pareggio)
								tavoloDaGioco.fermaTimer(); // senno' continuerebbe a scattare sul tavolo chiuso
								tavoloDaGioco.finestra.dispose();
								new Fine(p[1]);
								break;
						}
					}
					// se esco dal while, readLine ha dato null: il server ha chiuso

				} catch (Exception e) {
					System.out.println("Errore nell'ascolto: " + e.getMessage());
				}
			}
		});

		// gira in parallelo al resto del programma
		ascoltatore.start();
	}

	public void scriviListaGiocatori(String[] giocatori) {
		String testo = "Giocatori presenti: " + giocatori.length + "\n\n";
		for (int i = 0; i < giocatori.length; i++) {
			testo += giocatori[i];
			if (i == 0) {
				testo += " (creatore)";
			}
			testo += "\n";
		}
		areaGiocatori.setText(testo); // metodo 1: setText chiamato direttamente

		// sono il creatore se il primo nome della lista e' il mio
		creatore = giocatori[0].equalsIgnoreCase(nomeInviato);
		if (creatore) {
			// creatore: titolo che glielo dice e bottone arancione da premere
			labelAttesa.setText("Sei il creatore: avvia la partita quando vuoi");
			btnAvviaPartita.setText("AVVIA PARTITA");
			btnAvviaPartita.setBackground(Color.ORANGE);
		} else {
			// non creatore: deve solo aspettare, bottone bianco e spento
			labelAttesa.setText("In attesa che il creatore avvii la partita");
			btnAvviaPartita.setText("SOLO IL CREATORE PUO' AVVIARE");
			btnAvviaPartita.setBackground(Color.WHITE);
		}
		btnAvviaPartita.setEnabled(creatore);
	}

	// ###### METODI DI AUSILIO #######

	// vedere se è un numero accettabile
	public boolean isNum(String s) {
		if (s.length() == 0 || s.length() > 6) {
			return false; // vuota o troppo lunga per un int
		}
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c < '0' || c > '9') {
				return false; // trovato un carattere che non è una cifra
			}
		}
		return true;

	}

	// mettere bianchi i bottoni
	public void setBottoniBianchi(int numeroBottoneOrange) {
		if (numeroBottoneOrange != 1)
			btnVite1.setBackground(Color.WHITE);

		if (numeroBottoneOrange != 2)
			btnVite2.setBackground(Color.WHITE);

		if (numeroBottoneOrange != 3)
			btnVite3.setBackground(Color.WHITE);

		if (numeroBottoneOrange != 4)
			btnVite4.setBackground(Color.WHITE);

		if (numeroBottoneOrange != 5)
			btnVite5.setBackground(Color.WHITE);
	}

	public static void main(String[] args) {
		Client cliente = new Client();
		cliente.connetti();
		cliente.creaInterfacciaCliente();
	}
}
