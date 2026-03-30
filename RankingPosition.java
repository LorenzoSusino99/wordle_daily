

public class RankingPosition implements Comparable<RankingPosition>{
	private double score;
	private String playerName;
	private int position;
	
	public RankingPosition(int score, String playerName, int position) {
		this.score = score;
		this.playerName = playerName;
		this.position = position;
	}
	
	public RankingPosition() {}
	
	/**
	 * @return	La posizione in forma di Stringa
	 */
	public String toString() {
		return String.valueOf(position)+ playerName+ String.valueOf(score);
	}
	
	/**
	 * Compara due posizioni in classifica in base allo score
	 * 
	 * @return	0	se hanno lo stesso score
	 * 			<0	se d1<d2
	 * 			>0	se d2>d1
	 */
	@Override
    public int compareTo(RankingPosition other) {
        int scoreCompare = Double.compare(this.score, other.getScore());
        if (scoreCompare != 0) {
            return scoreCompare;
        }
        return this.playerName.compareTo(other.getPlayerName());
    }
	/**
	 * @return	score
	 */
	public double getScore() { return score;}
	/**
	 * @return	position
	 */
	public int getPosition() { return position;}
	
	/**
	 * @return	playerName
	 */
	public String getPlayerName() { return playerName;}
	/**
	 * Cambia il nome del giocatore
	 */
	public void setPlayerName(String name) { this.playerName = name; }
	/**
	 * Cambia lo score del giocatore
	 */
	public void setScore(double newScore) { this.score = newScore; }
	/**
	 * @return	cambia la posizione del giocatore
	 */
	public void setPosition(int pos) { this.position = pos; }
}
