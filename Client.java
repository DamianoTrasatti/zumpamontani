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
	JTextField insertNomeCrea, insertPinCrea, insertMaxGiocatoriCrea, insertSecondiAzioneCrea, insertSecondiKickCrea;
	JTextField insertNomeEntra, insertPinEntra;
	JButton btnVite1, btnVite2, btnVite3, btnVite4, btnVite5;

	// ATTRIBUTI PANNELLO sala di attesa
	JTextArea areaGiocatori;

	// ATTRIBUTI PANNELLO tavolo da gioco

	// ###### ATTRIBTI GIOCATORE #####
	boolean creatore = false;
	String nomeInviato;

	// ###### ATTRIBUTI STANZA DI ATTESA ######
	// attributo (non variabile locale) cosi' si potra' attivare anche dopo,
	// quando il creatore esce e il server sceglie il nuovo creatore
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
			finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

			// Configurazione pannello sinistro con layout nullo per usare setBounds
			leftPanel = new JPanel();
			leftPanel.setLayout(null);
			leftPanel.setBackground(Color.decode("#1C6634"));

			// --- NUOVO: NOME GIOCATORE (SINISTRA) ---
			JLabel labelNomeSx = new JLabel("Nome Giocatore:");
			labelNomeSx.setFont(new Font("Arial", Font.PLAIN, 18));
			labelNomeSx.setForeground(Color.BLACK);
			labelNomeSx.setBounds(50, 65, 200, 30);
			leftPanel.add(labelNomeSx);

			insertNomeCrea = new JTextField();
			insertNomeCrea.setBounds(50, 95, 200, 30);
			leftPanel.add(insertNomeCrea);

			// Label Titolo principale (spostato più in basso per fare spazio al nome)
			JLabel labelCreaPartita = new JLabel("CREA UNA STANZA");
			labelCreaPartita.setFont(new Font("Arial", Font.BOLD | Font.ITALIC, 40));
			labelCreaPartita.setForeground(Color.BLACK);
			labelCreaPartita.setBounds(50, 10, 400, 50);
			leftPanel.add(labelCreaPartita);

			// --- 1. CREA PIN (coordinate Y aggiornate) ---
			JLabel labelCreaPin = new JLabel("Crea PIN:");
			labelCreaPin.setFont(new Font("Arial", Font.PLAIN, 18));
			labelCreaPin.setForeground(Color.BLACK);
			labelCreaPin.setBounds(50, 160, 200, 30);
			leftPanel.add(labelCreaPin);

			insertPinCrea = new JTextField();
			insertPinCrea.setBounds(50, 195, 200, 30);
			leftPanel.add(insertPinCrea);

			// --- 2. SELEZIONA NUMERO VITE (coordinate Y aggiornate) ---
			JLabel labelVite = new JLabel("Seleziona numero vite per giocatore:");
			labelVite.setFont(new Font("Arial", Font.PLAIN, 18));
			labelVite.setForeground(Color.BLACK);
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

			// --- 3. MASSIMO NUMERO GIOCATORI (coordinate Y aggiornate) ---
			JLabel labelMaxGiocatori = new JLabel("Massimo numero giocatori:");
			labelMaxGiocatori.setFont(new Font("Arial", Font.PLAIN, 18));
			labelMaxGiocatori.setForeground(Color.BLACK);
			labelMaxGiocatori.setBounds(50, 350, 400, 30);
			leftPanel.add(labelMaxGiocatori);

			insertMaxGiocatoriCrea = new JTextField();
			insertMaxGiocatoriCrea.setBounds(50, 385, 200, 30);
			leftPanel.add(insertMaxGiocatoriCrea);

			// --- 4. SECONDI AZIONE E SECONDI KICK (coordinate Y aggiornate) ---
			JLabel labelSecondiAzione = new JLabel("Secondi azione:");
			labelSecondiAzione.setFont(new Font("Arial", Font.PLAIN, 18));
			labelSecondiAzione.setForeground(Color.BLACK);
			labelSecondiAzione.setBounds(50, 440, 180, 30);
			leftPanel.add(labelSecondiAzione);

			insertSecondiAzioneCrea = new JTextField();
			insertSecondiAzioneCrea.setBounds(50, 475, 160, 30);
			leftPanel.add(insertSecondiAzioneCrea);

			JLabel labelSecondiKick = new JLabel("Secondi kick:");
			labelSecondiKick.setFont(new Font("Arial", Font.PLAIN, 18));
			labelSecondiKick.setForeground(Color.BLACK);
			labelSecondiKick.setBounds(240, 440, 180, 30);
			leftPanel.add(labelSecondiKick);

			insertSecondiKickCrea = new JTextField();
			insertSecondiKickCrea.setBounds(240, 475, 160, 30);
			leftPanel.add(insertSecondiKickCrea);

			JButton inviaCreaStanza = new JButton("CREA LA STANZA");
			inviaCreaStanza.setBounds(50, 530, 180, 40);
			inviaCreaStanza.setBackground(Color.WHITE);
			inviaCreaStanza.addActionListener(e -> {
				String nome = insertNomeCrea.getText().trim();
				String pin = insertPinCrea.getText().trim();
				String maxGiocatori = insertMaxGiocatoriCrea.getText().trim();
				String secondiAzione = insertSecondiAzioneCrea.getText().trim();
				String secondiKick = insertSecondiKickCrea.getText().trim();

				if (nome.isEmpty() || pin.isEmpty() || maxGiocatori.isEmpty() || secondiAzione.isEmpty()
						|| secondiKick.isEmpty()) {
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
				if (!isNum(pin) || !isNum(maxGiocatori) || !isNum(secondiAzione) || !isNum(secondiKick)) {
					JOptionPane.showMessageDialog(finestra, "PIN, giocatori e secondi devono essere numeri");
					return;
				}
				int maxG = Integer.parseInt(maxGiocatori);
				if (maxG < 2 || maxG > 30) {
					JOptionPane.showMessageDialog(finestra, "I giocatori devono essere da 2 a 30");
					return;
				}

				nomeInviato = nome;
				// stesso ordine che si aspetta il server:
				// CREA-Nome-Pin-MaxGiocatori-Vite-SecondiAzione-SecondiKick
				inviaAlServer("CREA-" + nome + "-" + pin + "-" + maxGiocatori + "-" + viteSelezionate + "-"
						+ secondiAzione + "-" + secondiKick);
			});
			leftPanel.add(inviaCreaStanza);

			// --- CONFIGURAZIONE PANNELLO DESTRO (ENTRA IN UNA STANZA) ---
			rightPanel = new JPanel();
			rightPanel.setLayout(null); // Impostato a null per usare setBounds come a sinistra
			rightPanel.setBackground(Color.decode("#1C6634"));

			// Titolo principale Destro
			JLabel labelEntraPartita = new JLabel("ENTRA IN UNA STANZA");
			labelEntraPartita.setFont(new Font("Arial", Font.BOLD | Font.ITALIC, 40));
			labelEntraPartita.setForeground(Color.BLACK);
			labelEntraPartita.setBounds(50, 90, 450, 50);
			rightPanel.add(labelEntraPartita);

			// Nome Giocatore (Destra)
			JLabel labelNomeDx = new JLabel("Nome Giocatore:");
			labelNomeDx.setFont(new Font("Arial", Font.PLAIN, 18));
			labelNomeDx.setForeground(Color.BLACK);
			labelNomeDx.setBounds(50, 160, 200, 30);
			rightPanel.add(labelNomeDx);

			insertNomeEntra = new JTextField(); // Assicurati che sia dichiarata come variabile di classe
			insertNomeEntra.setBounds(50, 195, 200, 30);
			rightPanel.add(insertNomeEntra);

			// PIN (Destra)
			JLabel labelPinDx = new JLabel("Inserisci PIN Stanza:");
			labelPinDx.setFont(new Font("Arial", Font.PLAIN, 18));
			labelPinDx.setForeground(Color.BLACK);
			labelPinDx.setBounds(50, 250, 200, 30);
			rightPanel.add(labelPinDx);

			insertPinEntra = new JTextField(); // Assicurati che sia dichiarata come variabile di classe
			insertPinEntra.setBounds(50, 285, 200, 30);
			rightPanel.add(insertPinEntra);

			// Bottone Entra nella Stanza
			JButton inviaEntraStanza = new JButton("ENTRA NELLA STANZA");
			inviaEntraStanza.setBounds(50, 350, 200, 40);
			inviaEntraStanza.setBackground(Color.WHITE);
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
		finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		JPanel pannelloAttesa = new JPanel();
		pannelloAttesa.setLayout(null);
		pannelloAttesa.setBackground(Color.decode("#1C6634"));

		JLabel labelAttesa = new JLabel("In attesa che il creatore avvii la partita");
		labelAttesa.setFont(new Font("Arial", Font.BOLD, 28));
		labelAttesa.setForeground(Color.BLACK);
		labelAttesa.setBounds(50, 50, 900, 50);
		pannelloAttesa.add(labelAttesa);

		areaGiocatori = new JTextArea();
		areaGiocatori.setEditable(false); // l'utente non ci scrive
		areaGiocatori.setBounds(50, 130, 450, 430);
		pannelloAttesa.add(areaGiocatori);

		// bottone AVVIA PARTITA: lo vedono tutti, ma e' attivo solo per il creatore
		btnAvviaPartita = new JButton(creatore ? "AVVIA PARTITA" : "RISERVATO AL CREATORE");
		btnAvviaPartita.setFont(new Font("Arial", Font.BOLD, 20));
		btnAvviaPartita.setBounds(50, 600, 250, 50);
		btnAvviaPartita.setBackground(Color.WHITE);
		btnAvviaPartita.setEnabled(creatore); // true -> cliccabile, false -> grigio e non cliccabile
		btnAvviaPartita.addActionListener(e -> {
			try {
				// solo invio, NON chiamo inviaAlServer: quello poi resta fermo ad aspettare
				// la risposta (riceviStato) e bloccherebbe la finestra.
				// la risposta (INIZIO o ERRORE) la leggera' il thread in ascolto, da fare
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
			riceviStato();
			// implementare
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

			// se leggo PARTITA AVVIATA allora creo la schermata della partita new
			// jframe(Zompa montani gioco) e chiudo la finestra di attesa .dispose
			//

		} catch (Exception e) {
			System.out.println(e.getMessage());
			System.out.println("Errore durante la comunicazione col server");
			System.exit(1);
		}
	}

	// tutta la partita sara qui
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
								tavoloDaGioco = new TavoloGioco(Client.this, nomeInviato, p[1].split(";"), p[2], p[3]); // nome del client, nomi di tutti, pin, vite iniziali
								// ... più avanti: aprire il tavolo ...
								break; // esco da run(): il thread finisce

							case "ERRORE":
								btnAvviaPartita.setEnabled(creatore); // evita di premerlo due volte
								String messaggioErroreServer = p[1];
								JOptionPane.showMessageDialog(finestra, messaggioErroreServer, "Errore",
										JOptionPane.ERROR_MESSAGE);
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
		btnAvviaPartita.setText(creatore ? "AVVIA PARTITA" : "RISERVATO AL CREATORE");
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
