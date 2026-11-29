import com.atlaskid.app.ChildStateMachine;
import com.atlaskid.app.CommandVerifier;
import static com.atlaskid.app.ChildStateMachine.State.*;
import static com.atlaskid.app.ChildStateMachine.Event.*;

public class ControlCoreTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  check(ChildStateMachine.next(BOOTING,BOOT,true)==WAITING_FOR_PARENT);
  check(ChildStateMachine.next(WAITING_FOR_PARENT,APPROVE,true)==APPROVED);
  check(ChildStateMachine.next(APPROVED,ACTIVATE,true)==CHILD_ACTIVE);
  check(ChildStateMachine.next(CHILD_ACTIVE,OFFLINE,true)==CHILD_ACTIVE);
  check(ChildStateMachine.next(WAITING_FOR_PARENT,OFFLINE,true)==OFFLINE_LOCKED);
  check(ChildStateMachine.next(OFFLINE_LOCKED,CONNECT,true)==WAITING_FOR_PARENT);
  check(ChildStateMachine.next(CHILD_ACTIVE,EXPIRE,false)==TIME_EXPIRED);
  check(ChildStateMachine.next(TIME_EXPIRED,TASK,false)==TASK_MODE);
  check(ChildStateMachine.next(TASK_MODE,SUBMIT,false)==REWARD_PENDING);
  check(ChildStateMachine.next(REWARD_PENDING,REWARD,true)==WAITING_FOR_PARENT);
  check(ChildStateMachine.next(CHILD_ACTIVE,BOOT,true)==WAITING_FOR_PARENT);
  check(ChildStateMachine.next(CHILD_ACTIVE,LOCK,true)==LOCKED_BY_PARENT);
  check(ChildStateMachine.next(CHILD_ACTIVE,PAUSE,true)==PAUSED_BY_PARENT);
  check(ChildStateMachine.next(WAITING_FOR_PARENT,APPROVE,false)==TIME_EXPIRED);
  check(CommandVerifier.scoped("d","b",2,1,100,1000,500,"d","b"));
  check(!CommandVerifier.scoped("d","old",2,1,100,1000,500,"d","b"));
  check(!CommandVerifier.scoped("d","b",1,1,100,1000,500,"d","b"));
  check(!CommandVerifier.scoped("d","b",2,1,100,400,500,"d","b"));
  check(!CommandVerifier.scoped("other","b",2,1,100,1000,500,"d","b"));
  check(CommandVerifier.authentic(args[0],args[1],"unit-test-secret"));
  check(!CommandVerifier.authentic(args[0]+"tampered",args[1],"unit-test-secret"));
  check(!CommandVerifier.authentic(args[0],args[1],"wrong-secret"));
  System.out.println("21 Android core assertions passed");
 }
}
