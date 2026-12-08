import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.Timer; // il timer di Swing (non java.util.Timer): scatta sul thread della grafica

public class TavoloGioco {
	Client client;

	// ###### ATTRIBUTI PANNELLO + JFRAME ######
	JFrame finestra;
	JPanel leftPanel; // tavolo
	JPanel rightPanel; // cronaca
	JPanel playerPanel; // la mia carta e i bottoni (in basso dentro al leftPanel)
	JSplitPane splitPane;

	// ###### DATI DELLA PARTITA (arrivano dal messaggio PARTITA AVVIATA) ######
	int pinStanza;
	int numGiocatori;
	int numeroMano = 1; // la partita parte sempre dalla mano 1
	String nomeMazziere;
	int viteMax; // vite iniziali della stanza, serve per disegnare i pallini vuoti
	int secondiAzione; // secondi che ha ogni giocatore per muovere (servono al timer)

	// ###### TIMER DEL TURNO (solo visivo: chi decide davvero e' il server) ######
	Timer timerTurno; // scatta ogni secondo
	int secondiRimasti; // secondi che mancano al giocatore di turno
	int indiceTurnoTimer = 0; // di chi e' il timer che scorre (0 = nessun timer)
	// true quando nel mio turno ho gia' premuto Tieni o Scambia
	// (se il tempo scade e non ho mandato niente, il client manda TIENI E SCALA)
	boolean mossaInviata = false;
	// true se il timer che scorre e' quello del mazziere che deve dare le carte
	// (a 0 secondi: DAI LE CARTE invece di TIENI E SCALA)
	boolean timerMazziere = false;

	// ###### GIOCATORI ######
	// tutti i giocatori in ordine di gioco (indice 1 = primo della lista)
	ArrayList<GiocatoreClient> giocatori;

	// ###### CRONACA ######
	// tutte le righe arrivate con MOSSA, in ordine (ArrayList perche' cresce a ogni
	// mossa)
	ArrayList<String> cronaca = new ArrayList<>();
	// dove si vede la cronaca nel pannello di destra (si aggiorna in
	// aggiornaCronaca)
	JTextArea areaCronaca;
	// io: e' lo STESSO oggetto che sta nella lista, non una copia.
	// se cambio le vite da qui cambiano anche nella lista e viceversa
	GiocatoreClient giocatoreClient;

	// ###### COMPONENTI DA AGGIORNARE DURANTE LA PARTITA ######
	// attributi (non variabili locali) cosi' si potranno cambiare quando arrivano i
	// messaggi del server
	JLabel labelPin, labelGiocatori, labelMano, labelMazziere, labelTurno;
	JLabel labelCartaPlayer, labelNomePlayer, labelVitePlayer;
	// timer del turno nella mia parte in basso: numero dei secondi + barra
	JLabel labelSecondiPlayer;
	JProgressBar barraPlayer;
	JButton btnTieni, btnScambio;
	// "Dai le carte": visibile solo al nuovo mazziere a fine mano
	JButton btnDaiCarte;
	// paginazione: i posti sono 8, con piu' giocatori si scorre di 8 in 8
	JButton btnPaginaPrecedente, btnPaginaSuccessiva;
	int postiPerPagina = 8;
	// pagina mostrata: 0 = giocatori 1..8, 1 = giocatori 9..16, ...
	int paginaCorrente = 0;

	// un pannello per GIOCATORE (posizione i = giocatore i della lista, cioe'
	// indice i+1)
	// si vedono solo i pannelli della pagina corrente, gli altri sono nascosti
	JPanel[] pannelliGiocatori;
	// le label di ogni giocatore (stessa posizione del suo pannello)
	// le creo in creaGiocatori() e le aggiorna aggiornaPosti() con setText /
	// setIcon
	JLabel[] labelNomePosti;
	JLabel[] labelVitePosti;
	JLabel[] labelCartaPosti;
	// timer del turno sotto la carta di ogni posto: numero dei secondi + barra
	JLabel[] labelSecondiPosti;
	JProgressBar[] barraPosti;

	// carta dei posti un po' piu' piccola di quella in basso: sotto ci vanno numero
	// e barra
	int larghezzaCartaPosto = 80;
	int altezzaCartaPosto = 136;

	// nomeGiocatore = il mio nome (nomeInviato del Client)
	// giocatoriPresentiStanza = p[1].split(";") del messaggio PARTITA AVVIATA
	// stringPinStanza = p[2], stringViteMax = p[3], stringSecondiAzione = p[4]
	public TavoloGioco(Client client, String nomeGiocatore, String[] giocatoriPresentiStanza, String stringPinStanza,
			String stringViteMax, String stringSecondiAzione) {
		this.client = client;
		this.pinStanza = Integer.parseInt(stringPinStanza);
		this.viteMax = Integer.parseInt(stringViteMax);
		this.secondiAzione = Integer.parseInt(stringSecondiAzione);
		this.numGiocatori = giocatoriPresentiStanza.length;

		// creo un GiocatoreClient per ogni nome, nello stesso ordine del server
		this.giocatori = new ArrayList<>();
		for (int i = 0; i < giocatoriPresentiStanza.length; i++) {
			// tutti partono con le vite iniziali, indice da 1 come sul server
			GiocatoreClient g = new GiocatoreClient(giocatoriPresentiStanza[i], viteMax, i + 1);
			giocatori.add(g);

			// se e' il mio nome questo sono io
			if (giocatoriPresentiStanza[i].equalsIgnoreCase(nomeGiocatore)) {
				this.giocatoreClient = g;
			}
		}

		// creo array per ui: uno per GIOCATORE
		pannelliGiocatori = new JPanel[giocatori.size()];
		labelNomePosti = new JLabel[giocatori.size()];
		labelVitePosti = new JLabel[giocatori.size()];
		labelCartaPosti = new JLabel[giocatori.size()];
		labelSecondiPosti = new JLabel[giocatori.size()];
		barraPosti = new JProgressBar[giocatori.size()];

		// alla prima mano il mazziere e' il giocatore con indice 1 (posizione 0)
		this.nomeMazziere = giocatori.get(0).getNome();

		creaTavolo();
	}

	public void creaTavolo() {
		finestra = new JFrame("Zompa Montani gioco");
		finestra.setSize(1500, 750);
		finestra.setLocationRelativeTo(null); // al centro dello schermo (dopo setSize)
		finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		// ###### PANNELLO SINISTRO (TAVOLO) ######
		leftPanel = new JPanel();
		leftPanel.setLayout(null);
		leftPanel.setBackground(Color.decode("#1C6634"));

		// ###### PANNELLO DESTRO (CRONACA) ######
		rightPanel = new JPanel();
		rightPanel.setLayout(null);

		JLabel labelCronaca = new JLabel("Cronaca");
		labelCronaca.setFont(new Font("Arial", Font.BOLD, 20));
		labelCronaca.setBounds(15, 10, 350, 30);
		rightPanel.add(labelCronaca);

		// area di testo solo da leggere, dentro uno scroll per quando le righe sono
		// tante
		areaCronaca = new JTextArea();
		areaCronaca.setEditable(false);
		areaCronaca.setLineWrap(true); // le righe lunghe vanno a capo
		areaCronaca.setWrapStyleWord(true); // a capo tra le parole, non a meta'
		areaCronaca.setFont(new Font("Arial", Font.PLAIN, 14));
		JScrollPane scrollCronaca = new JScrollPane(areaCronaca);
		scrollCronaca.setBounds(15, 50, 350, 640);
		rightPanel.add(scrollCronaca);

		creaInfoPartita();
		creaGiocatori();
		creaParteGiocatore();
		creaBottoniPagina(); // in alto a destra nel leftPanel, sopra i posti

		// ###### SPLIT PANE: TAVOLO A SINISTRA, CRONACA A DESTRA ######
		splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
		splitPane.setDividerLocation(1100); // tavolo 1100 pixel, cronaca il resto (circa 400)
		splitPane.setDividerSize(3);

		finestra.add(splitPane);

		// riempio i pannelli dei giocatori (pagina 0) adesso che esistono tutte le
		// label e i bottoni
		aggiornaPosti();

		finestra.setVisible(true);
	}

	// riga in alto nel tavolo: pin, giocatori, mano, mazziere
	public void creaInfoPartita() {
		labelPin = new JLabel("Stanza: PIN " + pinStanza);
		labelPin.setFont(new Font("Arial", Font.BOLD, 18));
		labelPin.setForeground(Color.BLACK);
		labelPin.setBounds(20, 10, 170, 30);
		leftPanel.add(labelPin);

		labelGiocatori = new JLabel("Giocatori: " + numGiocatori);
		labelGiocatori.setFont(new Font("Arial", Font.PLAIN, 18));
		labelGiocatori.setForeground(Color.BLACK);
		labelGiocatori.setBounds(200, 10, 170, 30);
		leftPanel.add(labelGiocatori);

		labelMano = new JLabel("Mano n. " + numeroMano);
		labelMano.setFont(new Font("Arial", Font.PLAIN, 18));
		labelMano.setForeground(Color.BLACK);
		labelMano.setBounds(380, 10, 120, 30);
		leftPanel.add(labelMano);

		labelMazziere = new JLabel("Mazziere: " + nomeMazziere);
		labelMazziere.setFont(new Font("Arial", Font.PLAIN, 18));
		labelMazziere.setForeground(Color.BLACK);
		labelMazziere.setBounds(510, 10, 220, 30);
		leftPanel.add(labelMazziere);

		// di chi e' il turno e quanti secondi ha (si riempie con TURNO)
		labelTurno = new JLabel("");
		labelTurno.setFont(new Font("Arial", Font.BOLD, 18));
		labelTurno.setForeground(Color.BLACK);
		labelTurno.setBounds(740, 10, 245, 30); // finisce prima dei bottoni < > della paginazione
		leftPanel.add(labelTurno);
	}

	// un pannello per ogni giocatore, con dentro le sue label, la sua carta e il
	// suo timer
	// i pannelli stanno su 2 file da 4: il giocatore i va nel posto i % 8
	// (giocatori 0 e 8 hanno lo stesso posto, ma se ne vede uno alla volta: dipende
	// dalla pagina)
	public void creaGiocatori() {
		int larghezza = 255; // (1080 - 3 spazi da 20) / 4
		int altezza = 210;
		int spazio = 20; // spazio tra un rettangolo e l'altro

		for (int i = 0; i < giocatori.size(); i++) {
			GiocatoreClient g = giocatori.get(i);

			// in che posto va: 0..7, poi riga (0 o 1) e colonna (0..3)
			int posto = i % postiPerPagina;
			int riga = posto / 4;
			int colonna = posto % 4;
			int x = 10 + colonna * (larghezza + spazio);
			int y = 60 + riga * (altezza + spazio);

			// il pannello del giocatore
			JPanel pannello = new JPanel();
			pannello.setLayout(null);
			pannello.setBackground(Color.decode("#12402A")); // stesso verde del pannello del giocatore
			pannello.setBounds(x, y, larghezza, altezza);
			leftPanel.add(pannello);
			pannelliGiocatori[i] = pannello;

			// nome in alto a sinistra (non cambia mai: lo scrivo qui una volta sola)
			JLabel labelNome = new JLabel(g.getNome());
			labelNome.setFont(new Font("Arial", Font.BOLD, 18));
			labelNome.setForeground(Color.WHITE);
			labelNome.setBounds(10, 8, 150, 25);
			pannello.add(labelNome);
			labelNomePosti[i] = labelNome;

			// vite affianco al nome
			JLabel labelVite = new JLabel(scriviVite(g.getVite()));
			labelVite.setFont(new Font("Arial", Font.BOLD, 16));
			labelVite.setForeground(Color.ORANGE);
			labelVite.setBounds(165, 8, 85, 25);
			pannello.add(labelVite);
			labelVitePosti[i] = labelVite;

			// carta sotto, al centro (l'immagine la mette aggiornaPosti)
			JLabel labelCarta = new JLabel();
			labelCarta.setBounds((larghezza - larghezzaCartaPosto) / 2, 40, larghezzaCartaPosto, altezzaCartaPosto);
			pannello.add(labelCarta);
			labelCartaPosti[i] = labelCarta;

			// sotto la carta: numero dei secondi e barra del timer
			// (nascosti: si vedono solo quando e' il turno di questo giocatore)
			JLabel labelSecondi = new JLabel("");
			labelSecondi.setFont(new Font("Arial", Font.BOLD, 16));
			labelSecondi.setForeground(Color.WHITE);
			labelSecondi.setBounds(15, 182, 35, 20);
			labelSecondi.setVisible(false);
			pannello.add(labelSecondi);
			labelSecondiPosti[i] = labelSecondi;

			// durata della barra = secondi per l'azione (arrivati con PARTITA AVVIATA),
			// parte piena
			JProgressBar barra = new JProgressBar(0, secondiAzione);
			barra.setValue(secondiAzione);
			barra.setBounds(50, 185, 190, 14);
			barra.setVisible(false);
			pannello.add(barra);
			barraPosti[i] = barra;
		}
	}

	// quante pagine servono: divisione arrotondata per eccesso
	// es. 8 giocatori -> 1 pagina, 9 -> 2, 17 -> 3
	public int numeroPagine() {
		return (giocatori.size() + postiPerPagina - 1) / postiPerPagina;
	}

	// bottoni < e > per la paginazione (in alto a destra, sopra i posti dei
	// giocatori)
	// servono per guardare le altre pagine: al turno dopo la pagina torna su chi
	// deve giocare
	public void creaBottoniPagina() {
		btnPaginaPrecedente = new JButton("<");
		btnPaginaPrecedente.setFont(new Font("Arial", Font.BOLD, 16));
		btnPaginaPrecedente.setBounds(990, 12, 50, 30);
		btnPaginaPrecedente.setBackground(Color.WHITE);
		btnPaginaPrecedente.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// pagina precedente (giocatori 8 prima), se non sono gia' alla prima
				if (paginaCorrente > 0) {
					paginaCorrente--;
					aggiornaPosti();
				}
			}
		});
		leftPanel.add(btnPaginaPrecedente);

		btnPaginaSuccessiva = new JButton(">");
		btnPaginaSuccessiva.setFont(new Font("Arial", Font.BOLD, 16));
		btnPaginaSuccessiva.setBounds(1045, 12, 50, 30);
		btnPaginaSuccessiva.setBackground(Color.WHITE);
		btnPaginaSuccessiva.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// pagina successiva (giocatori 8 dopo), se non sono gia' all'ultima
				if (paginaCorrente < numeroPagine() - 1) {
					paginaCorrente++;
					aggiornaPosti();
				}
			}
		});
		leftPanel.add(btnPaginaSuccessiva);
	}

	public void creaParteGiocatore() {
		playerPanel = new JPanel();
		playerPanel.setLayout(null);
		playerPanel.setBackground(Color.decode("#12402A")); // verde piu' scuro del tavolo
		playerPanel.setBounds(10, 520, 1080, 180); // in basso, largo quasi quanto il tavolo
		leftPanel.add(playerPanel);

		// la carta: se e' null e' coperta e mostro il dorso, altrimenti la carta vera
		String percorsoCarta;
		if (giocatoreClient.getCarta() == null) {
			percorsoCarta = "image/Dorso.png";
		} else {
			percorsoCarta = giocatoreClient.getCarta().getPercorsoImmagineCarta();
		}
		labelCartaPlayer = new JLabel(caricaImmagine(percorsoCarta, 90, 152));
		labelCartaPlayer.setBounds(15, 14, 90, 152);
		playerPanel.add(labelCartaPlayer);

		labelNomePlayer = new JLabel(giocatoreClient.getNome());
		labelNomePlayer.setFont(new Font("Arial", Font.BOLD, 26));
		labelNomePlayer.setForeground(Color.WHITE);
		labelNomePlayer.setBounds(130, 15, 400, 35);
		playerPanel.add(labelNomePlayer);

		labelVitePlayer = new JLabel("Vite: " + scriviVite(giocatoreClient.getVite()));
		labelVitePlayer.setFont(new Font("Arial", Font.BOLD, 20));
		labelVitePlayer.setForeground(Color.ORANGE);
		labelVitePlayer.setBounds(130, 55, 400, 30);
		playerPanel.add(labelVitePlayer);

		// il mio timer: sotto le vite, prima il numero dei secondi e poi la barra
		// (nascosti: si vedono solo nel mio turno, li accendiamo dopo)
		labelSecondiPlayer = new JLabel("");
		labelSecondiPlayer.setFont(new Font("Arial", Font.BOLD, 20));
		labelSecondiPlayer.setForeground(Color.WHITE);
		labelSecondiPlayer.setBounds(130, 85, 40, 25);
		labelSecondiPlayer.setVisible(false);
		playerPanel.add(labelSecondiPlayer);

		// durata della barra = secondi per l'azione (arrivati con PARTITA AVVIATA),
		// parte piena
		barraPlayer = new JProgressBar(0, secondiAzione);
		barraPlayer.setValue(secondiAzione);
		barraPlayer.setBounds(175, 90, 355, 16);
		barraPlayer.setVisible(false);
		playerPanel.add(barraPlayer);

		btnTieni = new JButton("Tieni la carta");
		btnTieni.setFont(new Font("Arial", Font.BOLD, 16));
		btnTieni.setBounds(130, 115, 180, 40);
		btnTieni.setBackground(Color.WHITE);
		btnTieni.setEnabled(false); // nasce spento: si accende solo con TURNO del mio indice
		btnTieni.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// spengo subito i bottoni: cosi' non si puo' premere due volte
				// (si riaccendono solo con il prossimo TURNO che tocca a me)
				btnTieni.setEnabled(false);
				btnScambio.setEnabled(false);

				// ho mosso: allo scadere del tempo non va mandato TIENI E SCALA
				mossaInviata = true;

				// mando la mossa al server tramite il client (il socket sta solo li')
				client.inviaMossa("TIENI");
			}
		});
		playerPanel.add(btnTieni);

		btnScambio = new JButton("Chiedi lo scambio");
		btnScambio.setFont(new Font("Arial", Font.BOLD, 16));
		btnScambio.setBounds(330, 115, 200, 40);
		btnScambio.setBackground(Color.ORANGE);
		btnScambio.setEnabled(false); // nasce spento: si accende solo con TURNO del mio indice
		btnScambio.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// spengo subito i bottoni: cosi' non si puo' premere due volte
				// (si riaccendono solo con il prossimo TURNO che tocca a me)
				btnTieni.setEnabled(false);
				btnScambio.setEnabled(false);

				// ho mosso: allo scadere del tempo non va mandato TIENI E SCALA
				mossaInviata = true;

				// mando la mossa al server tramite il client (il socket sta solo li')
				client.inviaMossa("SCAMBIA");
			}
		});
		playerPanel.add(btnScambio);

		// bottone del mazziere: nascosto, si vede solo quando arriva PROSSIMO MAZZIERE
		// con il mio indice
		btnDaiCarte = new JButton("Dai le carte");
		// grande quanto tutta la zona in basso (sopra al timer): quando si vede, il resto e' nascosto
		btnDaiCarte.setFont(new Font("Arial", Font.BOLD, 34));
		btnDaiCarte.setBounds(15, 10, 1050, 70);
		btnDaiCarte.setBackground(Color.decode("#7CFC00")); // verde chiaro: si distingue dagli altri
		btnDaiCarte.setVisible(false);
		btnDaiCarte.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// lo nascondo subito: cosi' non si puo' premere due volte
				btnDaiCarte.setVisible(false);

				// ho dato le carte: allo scadere del tempo non va rimandato
				mossaInviata = true;

				// il server toglie le carte vecchie e da' quelle nuove (MANO, CARTA, TURNO)
				client.inviaMossa("DAI LE CARTE");
			}
		});
		playerPanel.add(btnDaiCarte);
	}

	// ###### MESSAGGI DEL SERVER ######

	// MANO-numeroMano-indiceMazziere-vite1;vite2;...
	// stringNumeroMano = p[1], stringIndiceMazziere = p[2], vite = p[3].split(";")
	// nuova mano: aggiorna mano e mazziere in alto, vite di tutti, carte tutte
	// coperte
	public void nuovaMano(String stringNumeroMano, String stringIndiceMazziere, String[] vite) {
		// nuova mano: nessun timer finche' non arriva TURNO
		fermaTimer();

		// nuova mano: la cronaca riparte da zero (si vede solo quello che succede in
		// questa mano)
		cronaca.clear();
		aggiornaCronaca();

		// numero della mano in alto
		numeroMano = Integer.parseInt(stringNumeroMano);
		labelMano.setText("Mano n. " + numeroMano);

		// mazziere in alto (gli indici partono da 1, la lista da 0)
		int indiceMazziere = Integer.parseInt(stringIndiceMazziere);
		nomeMazziere = giocatori.get(indiceMazziere - 1).getNome();
		labelMazziere.setText("Mazziere: " + nomeMazziere);

		// vite di ogni giocatore nello stesso ordine dell'ArrayList (0 = eliminato)
		for (int i = 0; i < giocatori.size(); i++) {
			GiocatoreClient g = giocatori.get(i);
			int viteGiocatore = Integer.parseInt(vite[i]);
			g.setVite(viteGiocatore);
			g.setEliminato(viteGiocatore == 0);
			g.setCarta(null); // nuova mano: tutte coperte, la mia arriva subito dopo con CARTA
		}

		// ridisegno vite e carte sul tavolo
		aggiornaPosti();

		// i bottoni si attivano solo quando arriva TURNO con il mio indice
		btnTieni.setEnabled(false);
		btnScambio.setEnabled(false);

		// le carte sono state date: il bottone del mazziere non serve piu'
		rendiTastiVisibili();
	}

	// PROSSIMO MAZZIERE-indice (a tutti, a fine mano se la partita continua)
	// stringIndice = p[1]
	// se il nuovo mazziere sono io mostro il bottone "Dai le carte", gli altri
	// aspettano
	public void prossimoMazziere(String stringIndice) {
		// si aspetta il mazziere: nessun timer
		fermaTimer();

		int indiceMazziere = Integer.parseInt(stringIndice);
		String nome = giocatori.get(indiceMazziere - 1).getNome();

		// controllo: sono io il nuovo mazziere (e sono ancora in vita)?
		boolean sonoIo = false;
		if (indiceMazziere == giocatoreClient.getIndice()) {
			// l'indice e' il mio: sono il mazziere...
			if (!giocatoreClient.isEliminato()) {
				// ...e sono ancora in vita
				sonoIo = true;
			}
		}

		if (sonoIo) {
			labelTurno.setText("Sei il mazziere: dai le carte");
			rendiTastiInvisibili();
		} else {
			labelTurno.setText(nome + " sta per dare le carte");
			btnDaiCarte.setVisible(false);
		}

		// anche il mazziere ha un tempo per dare le carte: parte il timer sul suo posto
		// (se scade e sono io il mazziere, il client da' le carte da solo)
		avviaTimer(indiceMazziere);
		timerMazziere = true; // dopo avviaTimer, che lo rimette a false
	}

	// PER IL GIOCATORE CHE STA GIOCANDO !!!!
	// CARTA-numero-seme (arriva solo a me)
	// stringNumero = p[1], seme = p[2] (le speciali hanno numero 0)
	// la mia nuova carta: la metto al mio posto nella lista (trovato con il mio
	// indice)
	public void nuovaCarta(String stringNumero, String seme) {
		// e' una mostraCarta con il mio indice
		// (il mio oggetto e' lo stesso di giocatoreClient, quindi cambia anche la mia
		// parte in basso)
		mostraCarta(String.valueOf(giocatoreClient.getIndice()), stringNumero, seme);
	}

	// SCOPERTA-indice-numero-seme (a tutti)
	// stringIndice = p[1], stringNumero = p[2], seme = p[3]
	// a chi ha il cavallo o il re hanno chiesto lo scambio: la sua carta si gira
	// per tutti
	public void cartaScoperta(String stringIndice, String stringNumero, String seme) {
		mostraCarta(stringIndice, stringNumero, seme);
	}

	// MANO FINITA-numero,seme;numero,seme;... (a tutti)
	// carte = p[1].split(";") -> una carta per ogni giocatore, nell'ordine della
	// lista (x = eliminato)
	// fine mano: tutte le carte si scoprono
	public void manoFinita(String[] carte) {
		// la mano e' finita: il timer si ferma
		fermaTimer();

		for (int i = 0; i < carte.length; i++) {
			// x = giocatore eliminato: non ha carta, salto
			if (carte[i].equals("x")) {
				continue;
			}

			// "5,Coppe" -> numero 5, seme Coppe
			String[] carta = carte[i].split(",");
			giocatori.get(i).setCarta(new Carta(Integer.parseInt(carta[0]), carta[1]));
		}

		// ridisegno una volta sola alla fine (non per ogni carta)
		aggiornaPosti();

		// la mano e' finita: nessuno puo' muovere
		labelTurno.setText("Mano finita");
		btnTieni.setEnabled(false);
		btnScambio.setEnabled(false);
	}

	// FINE MANO-vite1;vite2;... (a tutti)
	// vite = p[1].split(";") -> le vite di ogni giocatore dopo il controllo di fine
	// mano (0 = eliminato)
	// le carte NON si toccano: restano scoperte come le ha messe MANO FINITA
	public void fineMano(String[] vite) {
		for (int i = 0; i < giocatori.size(); i++) {
			GiocatoreClient g = giocatori.get(i);
			int viteGiocatore = Integer.parseInt(vite[i]);
			g.setVite(viteGiocatore);
			g.setEliminato(viteGiocatore == 0);
		}

		// ridisegno: pallini aggiornati, chi e' arrivato a 0 diventa grigio
		aggiornaPosti();
	}

	// MOSSA-testo (a tutti)
	// testo = p[1], es. "Mario scambia la carta con Luigi"
	// aggiunge la riga alla cronaca e la ridisegna
	public void aggiungiCronaca(String testo) {
		cronaca.add(testo);
		aggiornaCronaca();
	}

	// TEMPO SCADUTO-indice (a tutti)
	// stringIndice = p[1]: il giocatore che non ha mosso in tempo ha perso una vita
	// la tolgo io nei dati del client (ogni client lo fa da solo quando riceve la
	// notizia)
	public void tempoScaduto(String stringIndice) {
		int indice = Integer.parseInt(stringIndice);
		GiocatoreClient g = giocatori.get(indice - 1); // indice da 1, lista da 0
		if (g.getVite() > 0) {
			g.setVite(g.getVite() - 1);
		}
		aggiornaPosti(); // ridisegno i pallini
	}

	// mette la carta al giocatore con quell'indice e la mostra sul tavolo
	// la usano CARTA (il mio indice), SCOPERTA (l'indice del messaggio) e poi MANO
	// FINITA
	public void mostraCarta(String stringIndice, String stringNumero, String seme) {
		int indice = Integer.parseInt(stringIndice);
		Carta carta = new Carta(Integer.parseInt(stringNumero), seme);

		// indice da 1, lista da 0
		giocatori.get(indice - 1).setCarta(carta);

		// ridisegno: la carta si vede nel posto di quel giocatore
		aggiornaPosti();
	}

	// TURNO-indice (a tutti)
	// stringIndice = p[1] (i secondi sono l'attributo secondiAzione, arrivato con
	// PARTITA AVVIATA)
	// scrive in alto a chi tocca e quanti secondi ha; se tocca a me attiva i
	// bottoni
	public void nuovoTurno(String stringIndice) {
		int indiceTurno = Integer.parseInt(stringIndice);

		// chi deve muovere (indice da 1, lista da 0)
		String nomeTurno = giocatori.get(indiceTurno - 1).getNome();

		// tocca a me se l'indice e' il mio (e non sono eliminato)
		boolean tocaAMe = false;
		if (indiceTurno == giocatoreClient.getIndice()) {
			// l'indice e' il mio: e' il mio turno...
			if (!giocatoreClient.isEliminato()) {
				// ...e sono ancora in vita
				tocaAMe = true;
			}
		}

		// i secondi che scorrono si vedono nella barra: qui solo di chi e' il turno
		if (tocaAMe) {
			labelTurno.setText("Tocca a te!");
		} else {
			labelTurno.setText("Turno di " + nomeTurno);
		}

		// i bottoni si possono premere solo nel mio turno
		btnTieni.setEnabled(tocaAMe);
		btnScambio.setEnabled(tocaAMe);

		// la pagina segue il turno: mostro la pagina di chi deve muovere
		// divisione intera: indici 1..8 -> pagina 0, 9..16 -> pagina 1, ...
		paginaCorrente = (indiceTurno - 1) / postiPerPagina;
		aggiornaPosti();

		// parte il timer del giocatore di turno
		avviaTimer(indiceTurno);
	}

	// ###### TIMER DEL TURNO ######

	// fa partire il timer per il giocatore con questo indice: secondi pieni e poi
	// -1 ogni secondo
	public void avviaTimer(int indice) {
		// se c'era il timer del turno prima lo fermo: ne deve scorrere uno solo
		fermaTimer();

		indiceTurnoTimer = indice;
		secondiRimasti = secondiAzione;
		mossaInviata = false; // nuovo turno: nessuna mossa ancora mandata
		timerMazziere = false; // di base e' il timer di una mossa (prossimoMazziere lo mette a true)
		aggiornaTimer(); // barra piena subito, senza aspettare il primo secondo

		// ogni 1000 millisecondi Swing chiama actionPerformed (sul thread della
		// grafica)
		timerTurno = new Timer(1000, new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				secondiRimasti--;
				aggiornaTimer(); // numero, barra e colore

				// tempo finito: il timer si ferma e resta a 0
				// (cosa succede lo decide il server, che mandera' il prossimo TURNO)
				if (secondiRimasti <= 0) {
					timerTurno.stop();

					// tempo scaduto: spengo i bottoni (anche se non era il mio turno,
					// tanto in quel caso erano gia' spenti). si riaccendono con il prossimo TURNO
					// mio
					btnTieni.setEnabled(false);
					btnScambio.setEnabled(false);

					// se era il mio turno e non ho mandato niente:
					// - timer del mazziere -> do le carte da solo (DAI LE CARTE)
					// - timer di una mossa -> TIENI E SCALA (tengo la carta e perdo una vita)
					if (indiceTurnoTimer == giocatoreClient.getIndice()) {
						// era il mio turno...
						if (!mossaInviata) {
							// ...e non ho premuto niente
							mossaInviata = true; // cosi' non lo mando due volte
							if (timerMazziere) {
								btnDaiCarte.setVisible(false);
								client.inviaMossa("DAI LE CARTE");
							} else {
								client.inviaMossa("TIENI E SCALA");
							}
						}
					}
				}
			}
		});
		timerTurno.start();
	}

	// ferma il timer e nasconde tutte le barre
	// si usa quando la mano finisce, quando si aspetta il mazziere e a fine partita
	public void fermaTimer() {
		if (timerTurno != null) {
			timerTurno.stop();
		}
		indiceTurnoTimer = 0; // nessun timer
		aggiornaTimer(); // nasconde le barre
	}

	// mostra numero e barra del giocatore di turno (nel suo posto e, se sono io,
	// anche in basso)
	// si chiama a ogni secondo e quando cambia pagina (da aggiornaPosti)
	public void aggiornaTimer() {
		// prima nascondo tutto: poi accendo solo quello del giocatore di turno
		for (int i = 0; i < giocatori.size(); i++) {
			labelSecondiPosti[i].setVisible(false);
			barraPosti[i].setVisible(false);
		}
		labelSecondiPlayer.setVisible(false);
		barraPlayer.setVisible(false);

		// nessun timer che scorre: resta tutto nascosto
		if (indiceTurnoTimer == 0) {
			return;
		}

		// colore in base ai secondi: verde, giallo sotto 10, rosso sotto 5
		Color colore = coloreTimer(secondiRimasti);

		// accendo il timer nel pannello del giocatore di turno (indice da 1, array da
		// 0)
		// se il suo pannello e' in un'altra pagina e' nascosto, e il timer con lui
		int i = indiceTurnoTimer - 1;
		labelSecondiPosti[i].setText("" + secondiRimasti);
		labelSecondiPosti[i].setVisible(true);
		barraPosti[i].setValue(secondiRimasti);
		barraPosti[i].setForeground(colore);
		barraPosti[i].setVisible(true);

		// se il turno e' il mio lo mostro anche nella mia parte in basso
		if (indiceTurnoTimer == giocatoreClient.getIndice()) {
			labelSecondiPlayer.setText("" + secondiRimasti);
			labelSecondiPlayer.setVisible(true);
			barraPlayer.setValue(secondiRimasti);
			barraPlayer.setForeground(colore);
			barraPlayer.setVisible(true);
		}
	}

	// ###### AGGIORNAMENTO GRAFICA ######

	// legge l'ArrayList dei giocatori e aggiorna vite e carte sul tavolo
	// si chiama dopo aver cambiato i dati (nuova mano, carta scoperta, fine mano,
	// vite)
	// non crea niente: cambia solo testo e immagine delle label salvate in
	// creaGiocatori()
	public void aggiornaPosti() {
		// ciclo su TUTTI i giocatori: il giocatore i ha il suo pannello i
		for (int i = 0; i < giocatori.size(); i++) {
			GiocatoreClient g = giocatori.get(i);

			labelVitePosti[i].setText(scriviVite(g.getVite()));

			// eliminato: nome grigio
			if (g.isEliminato()) {
				labelNomePosti[i].setForeground(Color.GRAY);
			}

			// la carta si comporta come per i vivi: se c'e' si vede
			// (cosi' a fine mano la carta di chi e' appena stato eliminato resta scoperta)
			if (g.getCarta() != null) {
				// carta scoperta
				labelCartaPosti[i].setIcon(caricaImmagine(g.getCarta().getPercorsoImmagineCarta(), larghezzaCartaPosto,
						altezzaCartaPosto));
			} else if (g.isEliminato()) {
				// eliminato senza carta (dalla mano dopo): posto vuoto, niente dorso
				labelCartaPosti[i].setIcon(null);
			} else {
				// vivo con la carta coperta: dorso
				labelCartaPosti[i].setIcon(caricaImmagine("image/Dorso.png", larghezzaCartaPosto, altezzaCartaPosto));
			}
		}

		// ###### PAGINAZIONE: quali pannelli si vedono ######
		// prima nascondo tutti i pannelli...
		for (int i = 0; i < giocatori.size(); i++) {
			pannelliGiocatori[i].setVisible(false);
		}
		// ...poi mostro quelli della pagina corrente: da inizio fino a 8 giocatori
		// dopo,
		// fermandomi prima se i giocatori finiscono (es. 11 giocatori, pagina 1 -> da 8
		// a 10)
		int inizio = paginaCorrente * postiPerPagina; // pagina 0 -> 0, pagina 1 -> 8, pagina 2 -> 16
		for (int i = inizio; i < inizio + postiPerPagina && i < giocatori.size(); i++) {
			pannelliGiocatori[i].setVisible(true);
		}

		// bottoni della paginazione: < spento sulla prima pagina, > spento sull'ultima
		// (con 8 giocatori o meno c'e' una pagina sola: spenti tutti e due)
		btnPaginaPrecedente.setEnabled(paginaCorrente > 0);
		btnPaginaSuccessiva.setEnabled(paginaCorrente < numeroPagine() - 1);

		// cambiando pagina il giocatore di turno puo' essere in un altro posto (o in
		// un'altra pagina)
		aggiornaTimer();

		// la mia parte in basso: vite e carta
		labelVitePlayer.setText("Vite: " + scriviVite(giocatoreClient.getVite()));
		// stessa regola dei posti: se ho una carta si vede anche se sono appena stato
		// eliminato
		if (giocatoreClient.getCarta() != null) {
			labelCartaPlayer.setIcon(caricaImmagine(giocatoreClient.getCarta().getPercorsoImmagineCarta(), 90, 152));
		} else if (giocatoreClient.isEliminato()) {
			labelCartaPlayer.setIcon(null);
		} else {
			labelCartaPlayer.setIcon(caricaImmagine("image/Dorso.png", 90, 152));
		}
	}

	// legge l'ArrayList della cronaca e la scrive nell'area di testo, una riga per
	// mossa
	public void aggiornaCronaca() {
		String testo = "";
		for (String riga : cronaca) {
			testo += "- " + riga + "\n";
		}
		areaCronaca.setText(testo);

		// sposto il cursore in fondo: cosi' si vede sempre l'ultima mossa
		areaCronaca.setCaretPosition(testo.length());
	}

	// colore del timer in base ai secondi che restano
	// meno di 5 rosso, meno di 10 giallo, altrimenti verde
	public Color coloreTimer(int secondi) {
		if (secondi < 5) {
			return Color.RED;
		}
		if (secondi < 10) {
			return Color.YELLOW;
		}
		return Color.GREEN;
	}

	// ###### METODI DI AUSILIO ######

	// trasforma le vite in pallini: 2 vite su 3 -> "●●○"
	public String scriviVite(int vite) {
		String s = "";
		for (int i = 0; i < viteMax; i++) {
			if (i < vite) {
				s = s + "●";
			} else {
				s = s + "○";
			}
		}
		return s;
	}

	private void rendiTastiVisibili() {
		labelCartaPlayer.setVisible(true);
		labelNomePlayer.setVisible(true);
		labelVitePlayer.setVisible(true);
		btnTieni.setVisible(true);
		btnScambio.setVisible(true);
		btnDaiCarte.setVisible(false);
	}

	private void rendiTastiInvisibili(){
		labelCartaPlayer.setVisible(false);
		labelNomePlayer.setVisible(false);
		labelVitePlayer.setVisible(false);
		btnTieni.setVisible(false);
		btnScambio.setVisible(false);
		btnDaiCarte.setVisible(true);
	}

	// carica un'immagine (es. image/Coppe03.png) e la ridimensiona
	public ImageIcon caricaImmagine(String percorso, int larghezza, int altezza) {
		ImageIcon icona = new ImageIcon(percorso);
		Image img = icona.getImage().getScaledInstance(larghezza, altezza, Image.SCALE_SMOOTH);
		return new ImageIcon(img);
	}
}