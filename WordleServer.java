import java.io.*;

import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class WordleServer extends UnicastRemoteObject implements LogAndRegister {
	

	private static final int TIMEOUT = 5000;
	private RankingManager ranking;
	private List<RankingUpdate> callbacks = new ArrayList<RankingUpdate>();
	private Selector selector;
    private UsersManager players;
    private String secretWord;
    private ServerConfig settings;
    private ServerSocketChannel serverChannel;
    private Map<SocketChannel, WordlePlayer> logged = new HashMap<SocketChannel, WordlePlayer>();
    private MulticastSocket multicastSocket;
    private ExecutorService service;
    private static HashMap<String, LinkedBlockingQueue<String>> threadsQueue;
    
    /**
     * Carica le informazioni dal file di configurazione, carica gli utenti e la classifica
     * carica la parola segreta, apre il server, entra nel gruppo multicast e attiva un thread
     * che ascolta richieste di inoltro di partite nel gruppo multicast
     * 
     * @throws IOException 		se si verifica un errore durante l'apertura del server 
     * 							o nell'acquisizione dei dati dal file di configurazione
     * 		   RemoteException 	in caso di errori di configurazione del sistema RMI
     */
    protected WordleServer() throws RemoteException, IOException {
		super();
		this.settings = new ServerConfig("server_config.json");
		ranking = new RankingManager();
		players = new UsersManager();
		String lettura = DailyWord.getDailyWord();
		if(lettura == null) {
			lettura = DailyWord.generaParolaCasuale();
		}
		String dailyRead[] = lettura.split(":");
		secretWord = dailyRead[0];
		threadsQueue = new HashMap<String, LinkedBlockingQueue<String>>();
		service = new ThreadPoolExecutor(10, 20, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>());
		generateDailyWord(Integer.parseInt(dailyRead[1]), Integer.parseInt(dailyRead[2]));
		openServer();
		joinMulticastGroup();
		listenToForward();
	}
    /**
     * Chiude il server
     * 
     * @throws IOException 		in caso di errore di chiusura della serverSocket o del selector
     */
    public void endServer() {
    	service.shutdown();
    	try {
    		serverChannel.close();
			selector.close();
			System.out.println("Server chiuso");
		} catch (IOException e) {
			e.printStackTrace();
		}
    }
    /**
     * Inoltra il risultato di una partita di un giocatore nel gruppo multicast
     * 
     * @throws 	IOException 		se si verifica un errore nella connessione in fase di
     * 								ricezione dei pacchetti o di inoltro
     * 			SocketException		in caso di errore nell'apertura del socket
     */
    private void listenToForward() {
    	try {
	    	DatagramSocket socket = new DatagramSocket(settings.getPort());
	    	Thread forwardingThread = new Thread(() -> {
	            try {
	                MulticastSocket multicastSocket = new MulticastSocket();
	                while (true) {
	                    DatagramPacket packet = receivePacket(socket);
	                    forwardPacket(packet, multicastSocket, InetAddress.getByName(settings.getMulticastIp()), settings.getMulticastPort());
	                }
	            } catch (IOException e) {
	                e.printStackTrace();
	            }
	        });
	        forwardingThread.start();
    	} catch(SocketException e) {
    		System.out.println("Problemi durante l'inoltro delle notifiche ai client");
    	}
		
	}
    /**
     * Gestisce la ricezione dei pacchetti da inoltrare
     * 
     * @param 	socket				la socket utilizzata per la ricezione
     * @throws 	IOException 		se si verifica un errore nella connessione in fase di
     * 								ricezione dei pacchetti
     */
    private static DatagramPacket receivePacket(DatagramSocket socket) throws IOException{
        byte[] buffer = new byte[1024];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);
        
        return packet;
    }
    /**
     * Funzione di utilità per l'inoltro di un pacchetto
     * 
     * @param 	packet				il pacchetto da inoltrare
     * 			multicastSocket		la socket multicast a cui inviare
     * 			group				l'indirizzo del gruppo
     * 			port				la porta del gruppo
     * @throws 	IOException 		se si verifica un errore nella connessione in fase di
     * 								inoltro dei pacchetti
     */
    private static void forwardPacket(DatagramPacket packet, MulticastSocket multicastSocket,
                                      InetAddress group, int port) throws IOException {
        DatagramPacket forwardPacket = new DatagramPacket(packet.getData(), packet.getLength(), group, port);
        multicastSocket.send(forwardPacket);
    }
    /**
     * Accede al gruppo di multicast
     * 
     * @throws 	IOException 		se si verifica un errore nell'unione al gruppo
     */
	public void joinMulticastGroup() throws IOException {
        multicastSocket = new MulticastSocket(settings.getMulticastPort());
        multicastSocket.joinGroup(InetAddress.getByName(settings.getMulticastIp()));
    }
    
	/**
     * Funzione che genera la parola giornaliera e 
     * lancia un thread che genera una nuova parola ogni 24h
     * 
     * @param	day		giorno relativo all'ultima secretWord
     * @param	month	mese relativo all'ultima secretWord
     */
    public void generateDailyWord(int day, int month) {
    	DailyWordGenerator generator = new DailyWordGenerator(day, month);
        generator.startGeneratingDailyWord();
    }
    
    /**
     * Apre il server, lo configura come non bloccante per la
     * comunicazione asincrona, lo regista a un selector
     * 
     * @throw IOException 	in caso di errore nell'apertura del server
     */
    public void openServer() throws IOException {
    	try {
	        serverChannel = ServerSocketChannel.open();
	        serverChannel.configureBlocking(false);
	        serverChannel.socket().bind(new InetSocketAddress(settings.getPort()));
	        selector = Selector.open();
	        serverChannel.register(selector, SelectionKey.OP_ACCEPT);
    	} catch (IOException e) {
 			System.out.println("Impossibile avviare il server nella porta: " 
 					+ settings.getPort().toString());
 			e.printStackTrace();
 		}
    }
    /**
     * Avvia il server e si pone pronto ad accettare richieste da nuovi client
     * o leggere le richieste dei client connessi
     * 
     * @throw IOException 	in caso di errori di tipo IO coi metodi select(), read(), accept()
     */
    public void start() throws IOException {
    	System.out.println("Server avviato!");
    	while (true) {
            int readyChannels = selector.select(TIMEOUT);
            if (readyChannels == 0) {
                continue;
            }
            Set<SelectionKey> selectedKeys = selector.selectedKeys();
            Iterator<SelectionKey> keyIterator = selectedKeys.iterator();
            while (keyIterator.hasNext()) {
                SelectionKey key = keyIterator.next();
                keyIterator.remove();
                if (!key.isValid()) {
                    continue;
                }
                if (key.isAcceptable()) {
                   accept(key);
                } else if (key.isReadable()) {
                    read(key);
                }
                
            }
        }
    }
    /**
     * Accetta le richieste da parte di un client, registra il socket alla select
     * e lo configura come non bloccante
     * 
     * @throw IOException 	in caso di errori di tipo IO nel setup del socket del client
     */
    private void accept(SelectionKey key) throws IOException {
    	 ServerSocketChannel serverSocketChannel = (ServerSocketChannel) key.channel();
         SocketChannel clientChannel = serverSocketChannel.accept();
         clientChannel.configureBlocking(false);
         clientChannel.register(selector, SelectionKey.OP_READ);
         System.out.println("Accepted new connection from client: " + clientChannel.getRemoteAddress());
    }
    /**
     * Legge e interpreta le richieste de clent connessi
     * 
     * @throw IOException 	in caso di errori di tipo IO nella comunicazione col client
     */
    private void read(SelectionKey key) throws IOException {
    	SocketChannel clientChannel = (SocketChannel) key.channel();
    	WordlePlayer player;
    	String message;
        try {
        	message = readResponse(clientChannel);
        
	        if (!playerLogged(clientChannel)) {
	            String username = message.trim();
	            player = players.findUser(username);
	            logged.put(clientChannel, player);
	            System.out.println("Nuovo utente connesso: " + username);
	        }else {
	        	String content[] = message.split(":");
	        	player = logged.get(clientChannel);
		        System.out.println("Received message from client " 
						+ clientChannel.getRemoteAddress() + ": " + message);
		        String response;
		        switch(content[0]) {
		        case "GET_RANKING":
		        	sendRanking(clientChannel);
		        	System.out.println("Ranking sent to " + clientChannel.getRemoteAddress());
		        	break;
		        case "STATS":
			        player = logged.get(clientChannel);
			        sendStatistics(clientChannel, player);
			        System.out.println("Stats sent to " + clientChannel.getRemoteAddress());
			        break;
		        case "START_GAME":
		        	System.out.println("SecretWord = " + secretWord);
		        	System.out.println(player.getLastSecretWord());
		        	if(player.getLastSecretWord().equals(secretWord)) {
		        		System.out.println(player.getUsername() + " ha già effettuato il suo tentativo!");
		        		response = "TRY_USED";
		        		sendMessage(response, clientChannel);
		        		break;
		        	}
		        	System.out.println(player.getUsername() + " può iniziare");
		        	response = "OK";
		        	sendMessage(response, clientChannel);
		        	LinkedBlockingQueue<String> threadQueue = new LinkedBlockingQueue<>();
		        	threadsQueue.put(player.getUsername(), threadQueue);
		        	CommunicationHandler game = new CommunicationHandler(player, clientChannel, threadQueue, this);
		        	service.execute(game);
		    		break;
		        case "GUESS":
		        	threadsQueue.get(player.getUsername()).offer(content[1]);
		        	break;
		        default:
					response = "INVALID_REQUEST";
					sendMessage(response, clientChannel);
					break;
		        }
	        }	
	    } catch (IOException e) {
	    	System.out.println("Errore fatale durante la fase di lettura");
            key.cancel();
            endServer();
        }
    }
    /**
     * Controlla se un utente è loggato
     * 
     * @return	true	se è presente nell'elenco di giocatori loggati
     * 			false	altrimenti
     */
    public synchronized boolean playerLogged(SocketChannel clientChannel) {
    	return logged.containsKey(clientChannel);
    }
    /**
     * Aggiorna il ranking
     * 
     * @throw	RemoteException		in caso di problemi con la callback
     */
	public void updateRanking() throws RemoteException {
    	List<RankingPosition> oldPodium = this.getPodium();
        ranking.updateRanking();
        List<RankingPosition> newPodium = this.getPodium();
        if(comparePodium(oldPodium, newPodium)) notifyRankingUpdate();
    }
	/**
     * Invia le statistiche dell'utente al client
     * 
     * @throw IOException 	in caso di errori di tipo IO nella comunicazione col client
     */
	public void sendStatistics(SocketChannel channel, WordlePlayer player) throws IOException {
    	String message = "";
		message += player.getUsername() + ";" +
				player.getScore() + ";" +
				player.getPlayedGames() + ";" +
				player.getGamesWon() + ";" + 
				player.getWinPercentage() + ";" +
				+ player.getLongestStreak() + ";" + 
				+ player.getActualStreak() + ";";
		for(int i = 0; i < 12; i++) {
			message += + player.getGuessDistribution()[i] + ";";
		}
		sendMessage(message, channel);
	}
    
	/**
     * Aggiorna i dati di un giocatore
     * 
     * @param	oldP		vecchio giocatore
     * @param	updatedP	giocatore aggiornato
	 * @throws RemoteException 
     */
	public synchronized void updatePlayerData(WordlePlayer oldP, WordlePlayer updatedP) throws RemoteException {
    	players.updatePlayer(oldP, updatedP);
    	updateRankingScore(updatedP);
    }
	/**
     * Aggiorna lo score nel ranking di un giocatore e notifica i client
     * in caso di cambio nel podio
     * 
     * @param	updatedP	giocatore aggiornato
     */
	public synchronized void updateRankingScore(WordlePlayer updatedP) throws RemoteException {
		List<RankingPosition> oldPodium = ranking.getPodium();
    	ranking.updatePlayerScore(updatedP.getUsername(), updatedP.getScore());
    	List<RankingPosition> newPodium = ranking.getPodium();
    	if(!comparePodium(oldPodium, newPodium)) notifyRankingUpdate();
    }
	/**
     * Invia la classifica a un client
     * 
     * @param	clientChannel	canale del client a cui inviare
     */
	public void sendRanking(SocketChannel clientChannel) {
		
    	List<RankingPosition> rankingList = ranking.getRanking();
    	String message = "";
    	int i = 1, j = 1;
    	for(RankingPosition position : rankingList) {
    		//controllo se l'utente non ha mai giocato
    		if(position.getScore() != 14) {
	    		message += i + ":" + position.getPlayerName() + "/" + position.getScore();
	    	    if (j < rankingList.size()) {
	    	        message += "-";
	    	    }
	    	    i++;
    		}
    	    j++;
    	}
    	if(message.equals("")) message = "CLASSIFICA VUOTA";
    	sendMessage(message, clientChannel);
    }
	/**
     * Fa una richiesta di tipo GET a un API per tradurre la secretWord
     * 
     * @param	word			la parola da tradurre
     * @return	String			la parola tradotta
     * 			""				in caso di problemi
     * @throw	IOException		in caso di errore con la comunicazione con l'API
     */
    public static String getTranslation(String word) {
       String endpointUrl = "https://api.mymemory.translated.net/get?q=" + word + "&langpair=en|it";
       try {
            URL url = new URL(endpointUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            return parseItalianTranslation(response.toString());

        } catch (IOException e) {
            System.out.println("Errore con la richieste HTTP GET a " + endpointUrl);
        }
        return new String("");
    }
    /**
     * Recupera dal GET HTTP la parola tradotta
     * 
     * @param	response		la risposta
     * @throw	Exception		in caso di problemi con il mapping JSON
     */
    private static String parseItalianTranslation(String response) {
    	try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode rootNode = objectMapper.readTree(response);

            String translation = rootNode
                    .path("responseData")
                    .path("translatedText")
                    .asText();

            return translation;
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
        
    }
    /**
     * Manda un messaggio a un client
     * 
     * @param	response		la risposta
     * @throw	Exception		in caso di problemi con il mapping JSON
     */
    public void sendMessage(String message, SocketChannel clientChannel) {
		byte[] messageBytes = message.getBytes();
		ByteBuffer buffer = ByteBuffer.allocate(messageBytes.length);
		buffer.put(messageBytes);
		buffer.flip();
        try {
        	while (buffer.hasRemaining()) {
        		clientChannel.write(buffer);
        	}
		} catch (IOException e) {
			Socket socket = clientChannel.socket();
		    InetAddress ipAddress = socket.getInetAddress();
		    String ip = ipAddress.getHostAddress();
			System.out.println("Problemi con la comunicazione col client " + ip);
		}
        buffer.clear();
	}
    /**
     * Gestisce la fase di login tramite RMI
     * 
     * @param	username			nome utente
     * @param	password			password
     * @param	callback			callback da aggingere all elenco degli utenti da notificare
     * @throw	RemoteException		in caso di problemi con la comunicazione RMI
     */

	@Override
	public WordlePlayer login(String username, String password, RankingUpdate callback) throws RemoteException {
		if( players.authenticate(username, password) ) {
			WordlePlayer player = players.findUser(username);
			if(logged.containsValue(player)) {
				System.out.println("Utente già connesso");
				return null;
			}
			callbacks.add(callback);
			return players.findUser(username);
		}
		System.out.println("Username o Password errati!");
		return null;
	}
	/**
     * Gestisce la fase di registrazione tramite RMI
     * 
     * @param	username			nome utente
     * @param	password			password
     * @throw	RemoteException		in caso di problemi con la comunicazione RMI
     */
	@Override
	public boolean register(String username, String password) throws RemoteException {
		if( players.addNewUser(username, password) ) {
			RankingPosition newPlayer = new RankingPosition(14, username, ranking.getSize());
			ranking.addPlayer(newPlayer);
			System.out.println("Nuovo utente ragistrato: " + username);
			return true;
		}
		System.out.println("Nome utente già esistente!");
		return false;
	}
	
    public List<RankingPosition> getPodium() throws RemoteException {
        return ranking.getPodium();
    }
    /**
     * Notifica le callback di cambiamenti nel podio
     * 
     * @throw	RemoteException		in caso di problemi con la comunicazione RMI
     */
    private void notifyRankingUpdate() throws RemoteException {
        for (RankingUpdate callback : callbacks) {
            callback.notifyRankingUpdate(ranking.getPodium());
        }
    }
    /**
     * Compara due podii per verificare se ci son stati cambiamenti
     * 
     * @param	older			vecchio podio
     * @param	newer			nuovo podio
     * @return	true			se sono uguali
     * 			false			altrimenti
     */
    private boolean comparePodium(List<RankingPosition> older, List<RankingPosition> newer) {
    	if(older.size() == newer.size()) {
    		for (int i = 0; i < older.size(); i++) {
    	        if (older.get(i).compareTo(newer.get(i)) != 0) {
    	            return false;
    	        }
    	    }
    		return true;
    	}
    	return false;
    }

	public int getPort() {
		return settings.getPort();
	}
	public String getIp() {
		return settings.getIp();
	}
	/**
     * Condivide una partita di un giocatore con l'intero gruppo multicast
     * 
     * @param	username		username del giocatore
     * @param	partita			messaggio segmentato con le informazioni
     * @throw	IOException		in caso di problemi con la comunicazione col gruppo multicast
     */
	public void share(String username, String[] partita) {
    	try {
			
	    	String message = new String();
	    	String result = new String();
	    	result = String.join("/",partita);
	    	message = username.concat(":").concat(result);
	    	byte[] buffer = message.getBytes();
	
	    	InetAddress group = InetAddress.getByName(settings.getMulticastIp());
	    	int port = settings.getMulticastPort();
	    	DatagramPacket packet = new DatagramPacket(buffer, buffer.length, group, port);
	    	multicastSocket.send(packet);
	    	
		} catch (IOException e) {
			System.out.println("Errore durante la condivisione della partita di " + username);
		}

    }
	/**
     * Legge la risposta inviata da un client
     * 
     * @param	clientChannel	il canale del client
     * @return	response		la risposta
     * @throw	IOException		in caso di problemi con la comunicazione col client
     */
	public static synchronized String readResponse(SocketChannel clientChannel) throws IOException{
        ByteBuffer buffer = ByteBuffer.allocate(1024);
    	while (clientChannel.read(buffer) <= 0) {
            // Attendere finché non ci sono dati disponibili nel canale
        }
    	int bytesRead = clientChannel.read(buffer);
        if (bytesRead == -1) {
        	throw new IOException("Connessione interrotta col server.");
        }
        buffer.flip();

        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);
        String response = new String(data).trim();
        buffer.clear();
        response = response.trim();
        return response;
    }
	public String getSecretWord() {
		return secretWord;
	}
	/**
     * Aggiorna i dati del giocatore nella lista loggati
     * 
     * @param	clientChannel	il canale da aggiornare
     * @param	updatedPlayer	i dati aggiornati del giocatore
     */
	public synchronized void updateLogged(SocketChannel clientChannel, WordlePlayer updatedPlayer) {
		logged.put(clientChannel, updatedPlayer);
	}
	/**
     * Rimuove una queue condivisa di un thread dall'elenco di quelle attive
     * 
     * @param	username		l'utente collegato che la stava utilizzando
     */
	public synchronized static void removeThreadQueue(String username) {
		threadsQueue.remove(username);
	}
}