import java.io.Serializable;

public class WordlePlayer implements Serializable{
	private static final long serialVersionUID = 1L;
	private String username;
    private String password;
    private int playedGames;
    private int gamesWon;
    private int winPercentage;
    private int actualStreak;
    private int longestStreak;
    private double score;
    private Integer[] guessDistribution;
    private String lastSecretWord;

    /**
     * Inizializza i parametri del giocatore
     * 
     * @param	username 	nome
     * @param	password	password
     */
    public WordlePlayer(String username, String password) {
        this.username = username;
        this.password = password;
        this.playedGames = 0;
        this.winPercentage = 0;
        this.actualStreak = 0;
        this.longestStreak = 0;
        this.gamesWon = 0;
        this.score = 14;
        this.lastSecretWord = new String("");
        initGuessDistribution();
    }
    /**
     * Inizializza i parametri del giocatore
     * 
     * @param	username 			nome
     * @param	password			password
     * @param	playedGames 		num. partite giocate
     * @param	winPercentage		percentuale di partite vinte
     * @param	actualStreak 		streak attuale di vittorie
     * @param	longestStreak		streak più lunga di vittorie
     * @param	gamesWon 			partite vinte
     * @param	guessDistribution	distribuzione dei risultati delle partite
     * @param	lastSecretWord 		ultima parola segreta tentata
     * @param	score				punteggio
     */
    public WordlePlayer(String username, String password, int playedGames, int winPercentage, int actualStreak, int longestStreak, int gamesWon, Integer[] guessDistribution, String lastSecretWord, double score) {
        this.username = username;
        this.password = password;
        this.playedGames = playedGames;
        this.winPercentage = winPercentage;
        this.actualStreak = actualStreak;
        this.longestStreak = longestStreak;
        this.gamesWon = gamesWon;
        this.guessDistribution = guessDistribution;
        this.score = score;
        this.lastSecretWord = lastSecretWord;
    }
    public WordlePlayer() {
    }
    
    /**
     * Inizializza la distribuzione dei tentativi
     */
    private void initGuessDistribution() {
    	this.guessDistribution = new Integer[12];
    	for(int i = 0; i < 12; i++) {
    		this.guessDistribution[i] = 0;
    	}
    }
    /**
     * Verifica le credenziali di un giocatore
     * 
     * @param	usn		username
     * @param	pswd	password
     * @return	true	se le credenziali sono corrette
     * 			false	altrimenti
     */
    public boolean verifyCredentials(String usn, String pswd){
        if(!username.equals(usn) || !password.equals(pswd)) return false;
    	return true;
    }
    /**
     * @return username
     */
    public String getUsername() {
		return username;
	}
    /**
     * @return password
     */
    public String getPassword() {
		return password;
	}
    public void setUsername(String username) {
		this.username = username;
	}
    
    public void setPassword(String password) {
		this.password = password;
	}
    /**
     * @return partite giocate
     */
	public int getPlayedGames() {
		return playedGames;
	}
	public void setPlayedGames(int playedGames) {
		this.playedGames = playedGames;
	}
	/**
     * @return percentuale di vittoria
     */
	public int getWinPercentage() {
		return winPercentage;
	}
	public void setWinPercentage(int winPercentage) {
		this.winPercentage = winPercentage;
	}
	/**
     * @return serie di vittorie attuale
     */
	public int getActualStreak() {
		return actualStreak;
	}
	
	public void setActualStreak(int actualStreak) {
		this.actualStreak = actualStreak;
	}
	/**
     * @return serie di vittorie più lunga
     */
	public int getLongestStreak() {
		return longestStreak;
	}
	public void setLongestStreak(int longestStreak) {
		this.longestStreak = longestStreak;
	}
	/**
     * @return partite vinte
     */
	public int getGamesWon() {
		return gamesWon;
	}
	public void setGamesWon(int gamesWon) {
		this.gamesWon = gamesWon;
	}
	/**
     * @return guess distribution
     */
	public Integer[] getGuessDistribution() {
		return guessDistribution;
	}
	public void setGuessDistribution(Integer[] guessDistribution) {
		this.guessDistribution = guessDistribution;
	}
	/**
     * Aumenta di 1 il quantitativo di partite vinte a un determinato tentativo
     * 
     * @param	tryNeeded	il tentativo a cui si ha vinto
     */
	public void updateGuessDistribution(Integer tryNeeded) {
		this.guessDistribution[tryNeeded - 1]++;
	}
	/**
     * Aumenta di 1 la serie di vittorie attuale
     */
	public void increaseActualStreak() {
		this.actualStreak++;
		if(actualStreak > longestStreak)
			this.longestStreak = actualStreak;
	}
	/**
     * Resetta la serie di vittorie attuale
     */
	public void resetActualStreak() {
		this.actualStreak = 0;
	}
	/**
     * Incrementa il quantitativo di partite giocate e aggiorna gli altri campi
     * in funzione del risultato
     * 
     * @param	win				se si ha vinto
     * @param	successfulTry	il numero di tentativi utilizzati
     */
	public void addGame(boolean win, int successfulTry) {
		this.playedGames++;
		if(win) {
			this.gamesWon++;
			increaseActualStreak();
			updateGuessDistribution(successfulTry);
		}
		else
			resetActualStreak();
		updateWinPercentage();
		updateScore(win, successfulTry);
	}
	/**
     * Aggiorna la percentuale di vittoria
     */
	private void updateWinPercentage() {
		this.winPercentage = (gamesWon / playedGames) * 100;
	}
	public String getLastSecretWord() {
		return lastSecretWord;
	}
	public void setLastSecretWord(String lastSecretWord) {
		this.lastSecretWord = lastSecretWord;
	}
	public double getScore() {
		return score;
	}
	/**
     * Aggiorna il punteggio calcolando la media dei tentativi
     * impiegati per vincere le partite, in caso di partita persa
     * viene fatta la media con 13 punti
     * 
     * @param	win				se si ha vinto
     * @param	successfulTry	il numero di tentativi utilizzati 
     * 
     */
	public void updateScore(boolean win, int successfulTry) {
		if(score == 14) score = 0;
		if(!win) {
			this.score = score + 13 / this.playedGames;
		}
		else {
			this.score = score + successfulTry / this.playedGames;
		}
	}
}
