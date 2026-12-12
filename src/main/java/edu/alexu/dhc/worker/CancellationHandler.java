
package edu.alexu.dhc.worker;
import edu.alexu.dhc.common.CancellationToken;
public class CancellationHandler {
    private final CancellationToken token;
    public CancellationHandler( CancellationToken token){
        this.token=token;
    }
    public void handleMessage(String message){
        if (message.equals("ABORT")){
            System.out.println("ABORT recived!");
        token.cancel();
        }
    }
}
