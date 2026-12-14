package app.sicharge;
import android.app.Application;
import android.os.PowerManager;
import android.provider.Settings;
import android.content.Intent;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33)
public class BatteryTipTest {
    Application app;
    @Before public void init(){
        app=RuntimeEnvironment.getApplication();
        app.getSharedPreferences("settings",0).edit().clear().commit();
        shadowOf(app).grantPermissions("android.permission.POST_NOTIFICATIONS");
    }
    @Test public void skipOnce(){
        try(org.robolectric.android.controller.ActivityController<Main> c=Robolectric.buildActivity(Main.class)){
            Main a=c.setup().get();
            assertTrue(a.menus.dialog.isShowing());
            a.menus.body.getChildAt(4).performClick();
            assertNull(a.menus.dialog);
        }
        try(org.robolectric.android.controller.ActivityController<Main> c=Robolectric.buildActivity(Main.class)){
            assertNull(c.setup().get().menus.dialog);
        }
    }
    @Test public void alreadyExempt(){
        shadowOf(app.getSystemService(PowerManager.class)).setIgnoringBatteryOptimizations(app.getPackageName(),true);
        try(org.robolectric.android.controller.ActivityController<Main> c=Robolectric.buildActivity(Main.class)){
            assertNull(c.setup().get().menus.dialog);
        }
    }
    @Test public void openSettingsAndReturn(){
        try(org.robolectric.android.controller.ActivityController<Main> c=Robolectric.buildActivity(Main.class)){
            Main a=c.setup().get();
            a.menus.body.getChildAt(2).performClick();
            Intent next=shadowOf(a).getNextStartedActivity();
            assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,next.getAction());
            c.pause().resume();
            assertNull(a.menus.dialog);
        }
    }
}