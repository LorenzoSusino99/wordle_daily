import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.fasterxml.jackson.core.JsonEncoding;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;

public class RankingManager {
    private final List<RankingPosition> rankingList = new ArrayList<>();
    private final File rankingFile;
    private final JsonFactory jsonFactory;
    
    /**
     * Inizializza la posizione del file ranking.json e carica i dati
     * 
     * @throws IOException se si verifica un errore durante il caricamento dei dati
     */
    public RankingManager() throws IOException {
		this.rankingFile = new File("ranking.json");
        this.jsonFactory = new JsonFactory();
        loadRanking();
    }
    
    /**
     * Aggiunge un giocatore al ranking e aggiorna la classifica
     * 
     * @param player	il giocatore da aggiungere
     */
    public void addPlayer(RankingPosition player) {
        rankingList.add(player);
        updateRanking();
    }
    /**
     * Ordina in modo crescente la classifica e la salva nel file ranking.json
     */
    public void updateRanking() {
    	Collections.sort(rankingList);
    	saveRanking();
    }
    /**
     * Recupera lo score di un giocatore
     * 
     * @param playerName	il nome del giocatore
     * @return lo score del giocatore
     * 		   -1 se non viene trovato il giocatore (implementa un Exception)
     */
    public double getPlayerScore(String playerName) {
        for (RankingPosition position : rankingList) {
            if (position.getPlayerName().equals(playerName)) {
                return position.getScore();
            }
        }
        return -1;
    }
    /**
     * Aggiorna lo score di un giocatore e aggiorna la classifica
     * 
     * @param playerName	il nome del giocatore
     * 		  newScore		il nuovo punteggio da assegnare
     */
    public void updatePlayerScore(String playerName, double newScore) {
    	for (RankingPosition position : rankingList) {
            if (position.getPlayerName().equals(playerName)) {
                position.setScore(newScore);
            }
        }
    	updateRanking();
    }
    /**
     * @return	int		La dimensione della classifica
     */
    public int getSize() {
    	return rankingList.size();
    }
    /**
     * @return	List<RankingPosition>	La classifica
     */
    public List<RankingPosition> getRanking() {
        return rankingList;
    }
    /**
     * Restituisce il podio della classifica
     * 
     * @return il podio
     */
    public List<RankingPosition> getPodium() {
    	 List<RankingPosition> podium = new ArrayList<>();
    	    
    	    for (RankingPosition position : rankingList) {
    	        int pos = position.getPosition();
    	        
    	        if (pos == 0) {
    	            podium.add(0, position); 
    	        } else if (pos == 1) {
    	            if (podium.size() < 1) {
    	                podium.add(position); 
    	            } else {
    	                podium.add(1, position); 
    	            }
    	        } else if (pos == 2) {
    	            if (podium.size() < 2) {
    	                podium.add(position); 
    	            } else {
    	                podium.add(2, position); 
    	            }
    	        }
    	    }
    	    
    	    return podium;
    }
    /**
     * Carica la classifica dal file JSON usando JsonFactory e JsonParser
     * 
     * @throws IOException se si verifica un errore l'acquisizione dei dati dal file
     */
    private void loadRanking() throws IOException {
    	if(rankingFile.length() == 0) {
    		System.out.println("Il file è vuoto");
    	}
    	else {
	        JsonFactory jsonFactory = new JsonFactory();
	        try (JsonParser jsonParser = jsonFactory.createParser(rankingFile)) {
	            jsonParser.setCodec(new ObjectMapper());
	
	            if (jsonParser.nextToken() != JsonToken.START_ARRAY) {
	                throw new IOException("Invalid file format");
	            }
	
	            while (jsonParser.nextToken() == JsonToken.START_OBJECT) {
	                RankingPosition rankingPosition = jsonParser.readValueAs(RankingPosition.class);
	                this.addPlayer(rankingPosition);
	            }
	        }
    	}
    }
    /**
     * Salva la classifica in un file JSON usando JsonGenerator
     * 
     * @throws IOException se si verifica un errore durante il salvataggio dei dati
     */
    private void saveRanking() {
    	try {
            JsonGenerator generator = jsonFactory.createGenerator(rankingFile, JsonEncoding.UTF8);
            generator.useDefaultPrettyPrinter();

            generator.writeStartArray();

            for (RankingPosition rp : rankingList) {
                generator.writeStartObject();
                generator.writeNumberField("position", rp.getPosition());
                generator.writeStringField("playerName", rp.getPlayerName());
                generator.writeNumberField("score", rp.getScore());
                generator.writeEndObject();
            }

            generator.writeEndArray();

            generator.flush();
            generator.close();

        } catch (IOException e) {
            System.out.println("Error while saving ranking to file: " + e.getMessage());
        }
    }
}

