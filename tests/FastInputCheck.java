import com.fastmod.FastInput;
import com.mojang.blaze3d.platform.InputConstants;

/** Fast 2 saved bindings keep their numeric IDs when translated to SDL. */
public class FastInputCheck {
    public static void main(String[] args) {
        if (FastInput.KEY_RIGHT_ALT != 346 || FastInput.KEY_PAGE_DOWN != 267) throw new AssertionError("legacy bindings changed");
        if (FastInput.nativeKey(FastInput.KEY_RIGHT_ALT) != InputConstants.KEY_RALT) throw new AssertionError("Right Alt");
        if (FastInput.nativeKey(FastInput.KEY_PAGE_DOWN) != InputConstants.KEY_PAGEDOWN) throw new AssertionError("PageDown");
        if (FastInput.legacyKey(InputConstants.KEY_Q) != FastInput.KEY_Q) throw new AssertionError("Q binding");
        if (FastInput.nativeKey(FastInput.KEY_UNKNOWN) != -1) throw new AssertionError("Unbound key");
        System.out.println("Fast legacy input checks passed");
    }
}
