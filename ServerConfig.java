import java.io.File;
import java.io.IOException;
import java.io.Serializable;

import com.fasterxml.jackson.databind.ObjectMapper;

public class ServerConfig implements Serializable{
	
	private String filename;
	private String multicastIp;
	private Integer multicastPort;
	private String ip;
	private Integer port;
	
	public ServerConfig() {}
	
	/**
	 * Carica i valori a partire dal file
	 * 
	 * @param	filename	il nome del file
	 */
	public ServerConfig(String filename) {
		this.filename = filename;
		loadValues();
	}
	/**
	 * @return port
	 */
	public Integer getPort() {
		return port;
	}
	/**
	 * @return ip
	 */
	public String getIp() {
		return ip;
	}
	/**
	 * Carica i valori dal file JSON
	 */
	public void loadValues() {
		ObjectMapper objectMapper = new ObjectMapper();
		File file = new File(filename);
		ServerConfig sc;
		try {
			sc = objectMapper.readValue(file, ServerConfig.class);
			this.port = sc.port;
			this.ip = sc.ip;
			this.multicastIp = sc.multicastIp;
			this.multicastPort = sc.multicastPort;
		} catch (IOException e) { e.printStackTrace(); }
	}
	/**
	 * @return ip multicast
	 */
	public String getMulticastIp() {
		return multicastIp;
	}
	/**
	 * @return porta multicast
	 */
	public Integer getMulticastPort() {
		return multicastPort;
	}
}
