import hashlib
import hmac
import os
from pathlib import Path
import shutil
import subprocess

def test_android_state_and_command_guard(tmp_path):
    root=Path(__file__).resolve().parents[1]
    home=Path(os.environ.get('JAVA_HOME',str(Path.home()/'.jdks'/'temurin-21.0.12.1')))
    javac=home/'bin'/'javac.exe';java=home/'bin'/'java.exe'
    if not javac.exists():
        javac=shutil.which('javac');java=shutil.which('java')
    assert javac and java,'A JDK is required to verify the Android state/crypto core'
    source=root/'android_app/app/src/main/java/com/atlaskid/app'
    subprocess.run([str(javac),'--release','17','-d',str(tmp_path),str(source/'ChildStateMachine.java'),str(source/'CommandVerifier.java'),str(root/'tests/java/ControlCoreTest.java')],check=True,capture_output=True)
    payload='{"action":"approve","nonce":"test"}'
    signature=hmac.new(b'unit-test-secret',payload.encode(),hashlib.sha256).hexdigest()
    result=subprocess.run([str(java),'-cp',str(tmp_path),'ControlCoreTest',payload,signature],check=True,capture_output=True,text=True)
    assert '21 Android core assertions passed' in result.stdout
