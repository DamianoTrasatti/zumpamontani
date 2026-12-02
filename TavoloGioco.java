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
import javax.swing.JSplitPane;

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

	// ###### GIOCATORI ######
	// tutti i giocatori in ordine di gioco (indice 1 = primo della lista)
	ArrayList<GiocatoreClient> giocatori;
	// io: e' lo STESSO oggetto che sta nella lista, non una copia.
	// se cambio le vite da qui cambiano anche nella lista e viceversa
	GiocatoreClient giocatoreClient;

	// ###### COMPONENTI DA AGGIORNARE DURANTE LA PARTITA ######
	// attributi (non variabili locali) cosi' si potranno cambiare quando arrivano i
	// messaggi del server
	JLabel labelPin, labelGiocatori, labelMano, labelMazziere;
	JLabel labelCartaPlayer, labelNomePlayer, labelVitePlayer;
	JButton btnTieni, btnScambio;

	// nomeGiocatore = il mio nome (nomeInviato del Client)
	// giocatoriPresentiStanza = p[1].split(";") del messaggio PARTITA AVVIATA
	// stringPinStanza = p[2], stringViteMax = p[3]
	public TavoloGioco(Client client, String nomeGiocatore, String[] giocatoriPresentiStanza, String stringPinStanza,
			String stringViteMax) {
		this.client = client;
		this.pinStanza = Integer.parseInt(stringPinStanza);
		this.viteMax = Integer.parseInt(stringViteMax);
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

		// alla prima mano il mazziere e' il giocatore con indice 1 (posizione 0)
		this.nomeMazziere = giocatori.get(0).getNome();

		creaTavolo();
	}

	public void creaTavolo() {
		finestra = new JFrame("Zompa Montani gioco");
		finestra.setSize(1500, 750);
		finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		// ###### PANNELLO SINISTRO (TAVOLO) ######
		leftPanel = new JPanel();
		leftPanel.setLayout(null);
		leftPanel.setBackground(Color.decode("#1C6634"));

		// ###### PANNELLO DESTRO (CRONACA) ######
		rightPanel = new JPanel();
		rightPanel.setLayout(null);

		creaInfoPartita();
		creaGiocatori();
		creaParteGiocatore();

		// ###### SPLIT PANE: TAVOLO A SINISTRA, CRONACA A DESTRA ######
		splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
		splitPane.setDividerLocation(1100); // tavolo 1100 pixel, cronaca il resto (circa 400)
		splitPane.setDividerSize(3);

		finestra.add(splitPane);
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
	}

	// due file da quattro rettangoli tra le scritte in alto e il pannello del giocatore
	public void creaGiocatori() {
		int larghezza = 255; // (1080 - 3 spazi da 20) / 4
		int altezza = 210;
		int spazio = 20; // spazio tra un rettangolo e l'altro
		int indiceGiocatoriPresenti = 0; // conta i rettangoli creati: 0..3 prima fila, 4..7 seconda fila

		for (int riga = 0; riga < 2; riga++) {
			for (int colonna = 0; colonna < 4; colonna++) {
				int x = 10 + colonna * (larghezza + spazio);
				int y = 60 + riga * (altezza + spazio);

				JPanel posto = new JPanel();
				posto.setLayout(null);
				posto.setBackground(Color.decode("#12402A")); // stesso verde del pannello del giocatore
				posto.setBounds(x, y, larghezza, altezza);
				leftPanel.add(posto);

				// se c'e' un giocatore per questo posto scrivo i suoi dati,
				// altrimenti il rettangolo resta vuoto (es. 3 giocatori -> 5 posti vuoti)
				if (indiceGiocatoriPresenti < giocatori.size()) {
					GiocatoreClient g = giocatori.get(indiceGiocatoriPresenti);

					// nome in alto a sinistra
					JLabel labelNome = new JLabel(g.getNome());
					labelNome.setFont(new Font("Arial", Font.BOLD, 18));
					labelNome.setForeground(Color.WHITE);
					labelNome.setBounds(10, 8, 150, 25);
					posto.add(labelNome);

					// vite affianco al nome
					JLabel labelVite = new JLabel(scriviVite(g.getVite()));
					labelVite.setFont(new Font("Arial", Font.BOLD, 16));
					labelVite.setForeground(Color.ORANGE);
					labelVite.setBounds(165, 8, 85, 25);
					posto.add(labelVite);

					// carta sotto, al centro: dorso se e' coperta (null), altrimenti la carta vera
					String percorsoCarta;
					if (g.getCarta() == null) {
						percorsoCarta = "image/Dorso.png";
					} else {
						percorsoCarta = g.getCarta().getPercorsoImmagineCarta();
					}
					JLabel labelCarta = new JLabel(caricaImmagine(percorsoCarta, 90, 152));
					labelCarta.setBounds((larghezza - 90) / 2, 45, 90, 152);
					posto.add(labelCarta);
				}

				indiceGiocatoriPresenti++; // un rettangolo in piu' a ogni iterazione
			}
		}
	}

	// parte del giocatore: la mia carta, nome, vite e bottoni (playerPanel in basso nel leftPanel)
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

		btnTieni = new JButton("Tieni la carta");
		btnTieni.setFont(new Font("Arial", Font.BOLD, 16));
		btnTieni.setBounds(130, 115, 180, 40);
		btnTieni.setBackground(Color.WHITE);
		btnTieni.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// qui poi si manda il messaggio al server
				System.out.println("Tieni la carta");
			}
		});
		playerPanel.add(btnTieni);

		btnScambio = new JButton("Chiedi lo scambio");
		btnScambio.setFont(new Font("Arial", Font.BOLD, 16));
		btnScambio.setBounds(330, 115, 200, 40);
		btnScambio.setBackground(Color.ORANGE);
		btnScambio.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// qui poi si manda il messaggio al server
				System.out.println("Chiedi lo scambio");
			}
		});
		playerPanel.add(btnScambio);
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

	// carica un'immagine (es. image/Coppe03.png) e la ridimensiona
	public ImageIcon caricaImmagine(String percorso, int larghezza, int altezza) {
		ImageIcon icona = new ImageIcon(percorso);
		Image img = icona.getImage().getScaledInstance(larghezza, altezza, Image.SCALE_SMOOTH);
		return new ImageIcon(img);
	}
}