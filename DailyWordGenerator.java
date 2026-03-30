import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DailyWordGenerator implements Runnable {
	private int day;
	private int month;
	private static final LocalTime ORARIO_PAROLA = LocalTime.of(5, 0, 0);
	public DailyWordGenerator(int day, int month) {
		this.day = day;
		this.month = month;
	}
	/**
     * Funzione che se il giorno della secretWord nel file non combacia
     * con quello attuale, allora genera una nuova secretWord
     * 
     */
    @Override
    public void run() {
    	LocalDateTime now = LocalDateTime.now();
        int today = now.getDayOfMonth();
        int thisMonth = now.getMonthValue();
        if(today != day || thisMonth != month)
        	DailyWord.generaParolaCasuale();
    }
    /**
     * Scheduler che avvia l'esecuzione del thread ogni 24h
     * 
     */
    public void startGeneratingDailyWord() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(this, tempoRimanente(), 24, TimeUnit.HOURS);
    }
    /**
     * Funzione che calcola il tempo che manca prima di 
     * generare una nuova parola
     * 
     * @return	i secondi rimanenti al cambio di parola
     */
    public static long tempoRimanente() {
    	LocalTime oraAttuale = LocalTime.now();
    	LocalTime prossimaEsecuzione = ORARIO_PAROLA;
        if (oraAttuale.isAfter(prossimaEsecuzione)) {
            prossimaEsecuzione = prossimaEsecuzione.plusHours(24);
        }
        return Duration.between(oraAttuale, prossimaEsecuzione).getSeconds();
    }
}