import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

// finestra di fine partita: mostra il vincitore oppure il pareggio
// messaggio = p[1] del messaggio FINE PARTITA, es. "Mario vince la partita"
// oppure "nessun giocatore in vita, pareggio"
public class Fine {
	JFrame finestra;

	public Fine(String messaggio) {
		finestra = new JFrame("Zompa Montani - fine partita");
		finestra.setSize(600, 300);
		finestra.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		finestra.setLocationRelativeTo(null); // al centro dello schermo

		JPanel pannello = new JPanel();
		pannello.setLayout(null);
		pannello.setBackground(Color.decode("#1C6634")); // stesso verde del tavolo

		JLabel labelTitolo = new JLabel("PARTITA FINITA", SwingConstants.CENTER);
		labelTitolo.setFont(new Font("Arial", Font.BOLD, 30));
		labelTitolo.setForeground(Color.WHITE);
		labelTitolo.setBounds(0, 40, 600, 40);
		pannello.add(labelTitolo);

		// il testo che arriva dal server: vincitore o pareggio
		JLabel labelRisultato = new JLabel(messaggio, SwingConstants.CENTER);
		labelRisultato.setFont(new Font("Arial", Font.BOLD, 22));
		labelRisultato.setForeground(Color.ORANGE);
		labelRisultato.setBounds(0, 110, 600, 35);
		pannello.add(labelRisultato);

		JButton btnEsci = new JButton("Esci");
		btnEsci.setFont(new Font("Arial", Font.BOLD, 16));
		btnEsci.setBounds(240, 180, 120, 40);
		btnEsci.setBackground(Color.WHITE);
		btnEsci.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				System.exit(0); // chiude il programma (e quindi anche il socket)
			}
		});
		pannello.add(btnEsci);

		finestra.add(pannello);
		finestra.setVisible(true);
	}
}
