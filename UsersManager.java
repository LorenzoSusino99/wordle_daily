import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.core.JsonEncoding;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;

public class UsersManager {
	private List<WordlePlayer> usersList = new ArrayList<WordlePlayer>();
	private final File usersFile;
    private final JsonFactory jsonFactory;
    
    /**
     * Inizializza la posizione del file JSON relativo agli utenti nel file system
     * carica gli utenti
     * 
     * @throws IOException	in caso di problemi di I/O durante la lettura degli utenti
     */
    public UsersManager() throws IOException {
        this.usersFile = new File("users.json");
        this.jsonFactory = new JsonFactory();
        loadUsers();
    }
    /**
     * Aggiorna i dati di un utente e li salva nel file JSON
     * 
     * @param oldPlayer		il giocatore da aggiornare
     * 		  newPlayer		il giocatore con i dati aggiornati
     */
    public void updatePlayer(WordlePlayer oldPlayer, WordlePlayer newPlayer) {
    	int i = usersList.indexOf(oldPlayer);
    	usersList.set(i, newPlayer);
    	saveUsers();
    }
    /**
     * Aggiunge un giocatore all'elenco e lo salva nel file JSON
     * 
     * @param player	l'utente da aggiungere
     * @return true		se l'inserimento va a buon fine
     * 		   false	se l'utente è già presente
     */
    public boolean addUser(WordlePlayer player) {
    	if(!userExists(player.getUsername())) {
	        usersList.add(player);
	        saveUsers();
	        return true;
    	}
    	System.out.println("Error: User already exists");
    	return false;
    }
    /**
     * Aggiunge un nuovo giocatore all'elenco e lo salva nel file JSON
     * 
     * @param username	il nome dell'utente da aggiungere
     * 		  password 	la password dell'utente
     * @return true		se l'inserimento va a buon fine
     * 		   false	se l'utente è già presente
     */
    public boolean addNewUser(String username, String password) {
    	if(!userExists(username)) {
	        usersList.add(new WordlePlayer(username, password));
	        saveUsers();
	        return true;
    	} 
    	System.out.println("Error: User already exists");
    	return false;
    }
    /**
     * Controlla se un utente è presente nell'elenco
     * 
     * @param username	l'utente da cercare
     * @return true		se l'utente è presente
     * 		   false	se l'utente non è presente
     */
    private boolean userExists(String username) {
        for (WordlePlayer user : usersList) {
            if (user.getUsername().equals(username)) {
                return true;
            }
        }
        return false;
    }
    /**
     * Cerca i dati di un utente a partire dal suo nome
     * 
     * @param playerName	il nome dell'utente da cercare
     * @return user		i dati dell'utente trovato
     * 		   null		se l'utente non è presente
     */
    public WordlePlayer findUser(String playerName) {
    	for (WordlePlayer user : usersList) {
            if (user.getUsername().equals(playerName)) {
                return user;
            }
        }
    	return null;
    }
    /**
     * Autentica un utente controllando nome e password
     * 
     * @param playerName	nome dell'utente da autenticare
     * 		  password		password dell'utente da autenticare
     * @return true		se l'autenticazione va a buon fine
     * 		   false	se i dati sono errati
     */
    public boolean authenticate(String playerName, String password) {
        for (WordlePlayer user : usersList) {
            if (user.verifyCredentials(playerName, password)) {
                return true;
            }
        }
        return false;
    }
    /**
     * Carica i dati degli utenti dal file JSON
     * 
     * @throw IOException se vi sono problemi con il caricamento
     */
    private void loadUsers() throws IOException {
    	if(usersFile.length() == 0) {
    		System.out.println("Il file utenti è vuoto");
    	}else {
	        JsonFactory jsonFactory = new JsonFactory();
	        try (JsonParser jsonParser = jsonFactory.createParser(usersFile)) {
	            jsonParser.setCodec(new ObjectMapper());
	
	            if (jsonParser.nextToken() != JsonToken.START_ARRAY) {
	                throw new IOException("Error: Invalid file format");
	            }
	            while (jsonParser.nextToken() == JsonToken.START_OBJECT) {
	                WordlePlayer player = jsonParser.readValueAs(WordlePlayer.class);
	                if(!this.addUser(player)) System.out.println("Error: Presence of duplicate users in the file");
	            }
	        }
    	}
    }
    /**
     * salva i dati degli utenti nel file JSON
     * 
     * @throw IOException in caso di problemi nel salvataggio dei dati
     */
    private void saveUsers() {
    	try {
            JsonGenerator generator = jsonFactory.createGenerator(usersFile, JsonEncoding.UTF8);
            
            
            generator.useDefaultPrettyPrinter();

            generator.writeStartArray();

            for (WordlePlayer wp : usersList) {
                generator.writeStartObject();
                generator.writeStringField("username", wp.getUsername());
                generator.writeStringField("password", wp.getPassword());
                generator.writeNumberField("score", wp.getScore());
                generator.writeNumberField("playedGames", wp.getPlayedGames());
                generator.writeNumberField("gamesWon", wp.getGamesWon());
                generator.writeNumberField("winPercentage", wp.getWinPercentage());
                generator.writeNumberField("actualStreak", wp.getActualStreak());
                generator.writeNumberField("longestStreak", wp.getLongestStreak());
                generator.writeStringField("lastSecretWord", wp.getLastSecretWord());
                generator.writeFieldName("guessDistribution");
                generator.writeStartArray();
                for(int i : wp.getGuessDistribution()) {
                   generator.writeNumber(i);
                }
                generator.writeEndArray();
                generator.writeEndObject();
            }

            generator.writeEndArray();

            generator.flush();
            generator.close();

        } catch (IOException e) {
            System.out.println("Error while saving user to file: " + e.getMessage());
        } 
    }
}
