import java.rmi.*;
import java.util.List;

public interface RankingUpdate extends Remote {
    void notifyRankingUpdate(List<RankingPosition> podium) throws RemoteException;
}
