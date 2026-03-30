import java.io.IOException;
import java.nio.channels.SocketChannel;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;

public class CommunicationHandler implements Runnable {
	private WordlePlayer player;
	private String secretWord;
	private SocketChannel clientChannel;
	private LinkedBlockingQueue<String> threadQueue;
	private WordleServer server;
	
	/**
     * Inizializza i campi del Thread
     * 
     * @param	player			il giocatore
     * @param	clientChannel	il canale al quale inviare le risposte
     * @param	threadQueue		la coda dalla quale recuperare le guess del client
     */
	public CommunicationHandler(WordlePlayer player, SocketChannel clientChannel, LinkedBlockingQueue<String> threadQueue, WordleServer server) {
		this.player = player;
		this.clientChannel = clientChannel;
		this.threadQueue = threadQueue;
		this.server = server;
	}
	/**
     * Inizializza la secretWord e avvia la partita con il client
     * 
     * @throw 	IOException 	in caso di errori di tipo IO nella comunicazione col client
     */
	@Override
	public void run() {
		try {
			secretWord = server.getSecretWord();
            startNewGame();
		}catch(IOException e) {
			e.printStackTrace();
		}
		
	}
	/**
     * Gestisce la partita con il client
     * 
     * @throw 	IOException 	in caso di errori di tipo IO nella comunicazione col client
     */
	public void startNewGame() throws IOException {
    	int i = 0;
    	boolean check = false;
    	String guess;
    	try {
	    	while(!check && i<12) {
	    		
				guess = threadQueue.take();
		        String response;
		        if(!DailyWord.controllaParola(guess)) {
		        	response = new String("WORD_NOT_PRESENT");
		        	server.sendMessage(response, clientChannel);
					continue;
		        }
		        response = "WORD_PRESENT:";
		        
		        Map<Character, Integer> freqSecret = calcolaFrequenze(secretWord); 
		        Map<Character, Integer> freqGuessed = calcolaFrequenze(guess);
		        if(guess.equals(secretWord)) {
		        	check = true;
		        	response = response.concat("++++++++++");
		        }else {
		        	
			        for (int j = 0; j < guess.length(); j++) {
			        	Character guessChar = guess.charAt(j);
			        	Character secretChar = secretWord.charAt(j);
			        	if(freqSecret.get(guessChar) == null)
			        		response = response.concat("X");
			        	else {
				            if (guessChar != secretChar) {
				            	
				            	if(freqGuessed.get(guessChar) > freqSecret.get(guessChar))
				            	{
				            		response = response.concat("X");
				            		freqGuessed.put(guessChar, freqGuessed.get(guessChar) - 1);
				            	} else
				            		response = response.concat("?");
				            		freqGuessed.put(guessChar, freqGuessed.get(guessChar) - 1);			            	
				            }
				            else {
				            	response = response.concat("+");
				            	freqSecret.put(secretChar, freqSecret.get(secretChar) - 1);
				            	freqGuessed.put(guessChar, freqGuessed.get(guessChar) - 1);
				            }
			        	}
			        }
			        
		        }
		        server.sendMessage(response, clientChannel);
				i++;
	    	}
    	 
    	WordlePlayer updatedPlayer = player;
    	updatedPlayer.setLastSecretWord(secretWord);
    	updatedPlayer.addGame(check, i);
    	server.updateLogged(clientChannel, updatedPlayer);
    	server.updatePlayerData(player, updatedPlayer);
    	server.sendMessage(WordleServer.getTranslation(secretWord), clientChannel);
    	}catch (InterruptedException e) {
    		clientChannel.close();
    		WordleServer.removeThreadQueue(player.getUsername());
			e.printStackTrace();
		}
    }
	/**
     * Funzione di utilità per evitare di fornire ? in caso di guess
     * che ripete più volte una lettera presente nella secretWord
     * ESEMPIO: secret = felpa, guess = mappa -> otterrei X??++ al posto di XXX++
     * 
     * @param 	word	la parola da esaminare
     * @return	HashMap	una mappa di frequenza di lettere nella parola
     */
	private Map<Character, Integer> calcolaFrequenze(String word) {
    	Map<Character, Integer> frequenze = new HashMap<>();
        for (char character : word.toCharArray()) {
            frequenze.put(character, frequenze.getOrDefault(character, 0) + 1);
        }
        return frequenze;
	}
}
