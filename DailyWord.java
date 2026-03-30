import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

public class DailyWord {
	private static final Path VOCABOLARIO_FILE = Paths.get("words.txt");
	private static final Path DAILY_WORD = Paths.get("secretWord.sw");
	private static final Random RANDOM = new Random();
	
	/**
     * Genera una parola segreta casuale a partire dal file del dizionario
     * 
     * @throws	IOException		In caso di errore nell' I/O col file
     */
	public static String generaParolaCasuale() {
		String secretWord;
		List<String> parole;
		try {
			parole = Files.readAllLines(VOCABOLARIO_FILE);
			int indiceCasuale = RANDOM.nextInt(parole.size());
			secretWord = parole.get(indiceCasuale);
			LocalDateTime now = LocalDateTime.now();
	        int day = now.getDayOfMonth();
	        int month = now.getMonthValue();
	        String completo = secretWord + ":" + day + ":" + month;
			BufferedWriter writer = Files.newBufferedWriter(DAILY_WORD);
	        writer.write(completo);
	        writer.close();
	        return completo;
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}
	/**
     * Controlla la presenza di una parola nel dizionario
     * 
     * @param	guessedWord		Parola da controllare
     * @return	true			Se la parola è presente
     * 			false			Se la parola non è presente
     * @throws	IOException		In caso d errore nella lettura del file
     */
	public static boolean controllaParola(String guessedWord) {
		List<String> parole;
		try {
			parole = Files.readAllLines(VOCABOLARIO_FILE);
			if(parole.contains(guessedWord))
	        return true;
		} catch (IOException e) {
			e.printStackTrace();
		}
		return false;
	}
	/**
     * Ottiene la parola memorizzata nel file
     * 
     * @return	String			la parola segreta contenuta nel file con data annessa
     * 			null			se il file è vuoto
     * @throws	IOException		In caso d errore nella lettura del file
     */
	public static String getDailyWord() {
		try (BufferedReader reader = Files.newBufferedReader(DAILY_WORD)) {
			String secretWord = reader.readLine();
	        if(secretWord != null) 
	        	return secretWord;
	    } catch (IOException e) {
	        System.out.println("Errore nella lettura della secretWord dal file");
	    }
		return null;
	}

}


  
