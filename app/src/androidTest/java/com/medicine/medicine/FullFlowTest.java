package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Doctor, patient and pharmacy with real logins and the real security rules, but on this computer:
 * start tools/local_firebase.py first. Skipped without it. Never touches the real project, because
 * both Firebase parts are pointed at the local ones before anything uses them.
 */
@RunWith(AndroidJUnit4.class)
public class FullFlowTest {
    private static final String HOST = "10.0.2.2";
    private static final String DOCUMENTS = "projects/esaglyk/databases/(default)/documents";
    private static final String PIN = "123456";

    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final Context context = instrumentation.getTargetContext();

    @BeforeClass
    public static void useLocalFirebase() {
        assumeTrue("tools/local_firebase.py is not running", isOpen(8787) && isOpen(9099));
        FirebaseAuth.getInstance().useEmulator(HOST, 9099);
        FirebaseFirestore.getInstance().useEmulator(HOST, 8787);
    }

    private static boolean isOpen(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(HOST, port), 2000);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Before
    public void createAccounts() throws Exception {
        save("roles/doc", "{'doctor':{'booleanValue':true},'name':{'stringValue':'Merdan Orazow'}}");
        save("roles/ph", "{'pharmacy':{'booleanValue':true}}");
        save("roles/ph2", "{'pharmacy':{'booleanValue':true}}");
    }

    @After
    public void logOut() {
        FirebaseAuth.getInstance().signOut();
        context.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void prescriptionGoesFromDoctorToPatientToPharmacy() throws Exception {
        logIn("ph");
        removeProducts();
        await(PharmacyStore.saveProfile("Şypa", "Aşgabat, Görogly 12", "+99312000000"));
        await(PharmacyStore.saveProduct(new Product(null, "Parasetamol 500 mg", 1250, 10)));
        await(PharmacyStore.saveProduct(new Product(null, "Amoksisillin 250 mg", 3000, 5)));
        logIn("ph2");
        removeProducts();
        await(PharmacyStore.saveProfile("Derman öýi", "Mary, Mollanepes 3", ""));
        await(PharmacyStore.saveProduct(new Product(null, "Parasetamol", 900, 50)));

        logIn("doc");
        assertTrue(await(PharmacyStore.names()).contains("Parasetamol 500 mg"));
        String address = PatientAddress.generate();
        Medicine first = new Medicine("Parasetamol", 2, "Günde 3 gezek, naharadan soň");
        Medicine second = new Medicine("Amoksisillin", 1);
        Map<String, Object> patient = new HashMap<>();
        patient.put("fullName", "Aýgözel Durdyýewa");
        patient.put("birthDate", "2010-10-05");
        patient.put("province", "Balkan");
        patient.put("city", "Balkanabat");
        patient.put("gender", "female");
        await(PrescriptionStore.saveNewPatient(address, patient, PIN, Arrays.asList(first, second)));
        await(PrescriptionStore.addPrescription(address,
                Collections.singletonList(new Medicine("Mistake", 1))));

        List<Prescription> written =
                Prescription.fromAll(await(PrescriptionStore.prescriptions(address).get(Source.SERVER)));
        assertEquals(2, written.size());
        Prescription mistake = written.get(0);
        Prescription right = written.get(1);
        assertEquals("Merdan Orazow", right.doctorName);
        assertEquals("Günde 3 gezek, naharadan soň", right.medicines.get(0).note);
        assertTrue(mistake.canCancel("doc", Collections.emptyMap()));
        await(PrescriptionStore.cancel(address, mistake.id));

        List<Basket> baskets = Basket.compare(right.medicines, Arrays.asList(
                await(PharmacyStore.find("Parasetamol")), await(PharmacyStore.find("Amoksisillin"))));
        assertEquals("Şypa", baskets.get(0).pharmacy.pharmacy);
        assertEquals(2 * 1250 + 3000, baskets.get(0).totalTenge);

        logIn("ph");
        assertTrue(PrescriptionStore.isDenied(failure(PrescriptionStore.openWithPin(address, "000000"))));
        await(PrescriptionStore.openWithPin(address, PIN));
        List<Prescription> open = Prescription.fromAll(
                await(PrescriptionStore.activePrescriptions(address).get(Source.SERVER)));
        assertEquals("the cancelled one is hidden", 1, open.size());
        Product stock = product("Parasetamol 500 mg");
        await(PrescriptionStore.give(address, right.id, right.medicines.get(0), stock.id));
        assertEquals(8, product("Parasetamol 500 mg").quantity);
        assertNotNull("given twice", failure(
                PrescriptionStore.give(address, right.id, right.medicines.get(0), stock.id)));
        assertEquals("stock taken only once", 8, product("Parasetamol 500 mg").quantity);

        logIn("doc");
        assertNotNull("cancelled after giving", failure(PrescriptionStore.cancel(address, right.id)));

        logIn("patient" + SystemClock.uptimeMillis());
        assertNotNull("wrong PIN", failure(PrescriptionStore.link(address, "000000", "2010-10-05")));
        await(PrescriptionStore.link(address, PIN, "2010-10-05"));
        Session.save(context, Role.USER);

        // Opening the app again goes straight to the patient's own page.
        UserActivity screen = (UserActivity) openApp(UserActivity.class);
        waitUntil("the patient's medicines", () -> text(screen, R.id.patient_name)
                .equals("Aýgözel Durdyýewa") && count(screen, R.id.patient_history) == 4);
        waitUntil("compare button", () -> screen.findViewById(R.id.patient_compare).isShown());
        shot("flow1_patient");
        onScreen(() -> screen.findViewById(R.id.patient_compare).performClick());
        SystemClock.sleep(2500);
        shot("flow2_compare");
        instrumentation.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
        onScreen(() -> screen.showTab(R.id.tab_pharmacies));
        waitUntil("pharmacies", () -> count(screen, R.id.pharmacy_rows) >= 2);
        SystemClock.sleep(600);
        shot("flow3_pharmacies");

        Instrumentation.ActivityMonitor first1 =
                instrumentation.addMonitor(MainActivity.class.getName(), null, false);
        onScreen(() -> Session.signOut(screen));
        Activity start = first1.waitForActivityWithTimeout(8000);
        assertNotNull(start);
        instrumentation.waitForIdleSync();
        assertNull(FirebaseAuth.getInstance().getCurrentUser());
        waitUntil("role buttons", () -> start.findViewById(R.id.main_doctor) != null);
        onScreen(start::finish);
    }

    @Test
    public void everyRoleOpensItsOwnScreenAndARemovedDoctorIsLoggedOut() throws Exception {
        logIn("doc");
        Session.save(context, Role.DOCTOR);
        ManActivity doctor = (ManActivity) openApp(ManActivity.class);
        waitUntil("own name", () -> text(doctor, R.id.textView6).contains("Merdan Orazow"));
        shot("flow4_doctor");
        onScreen(doctor::finish);

        save("roles/doc", "{'doctor':{'booleanValue':false}}");
        Instrumentation.ActivityMonitor start =
                instrumentation.addMonitor(MainActivity.class.getName(), null, false);
        context.startActivity(new Intent(context, ManActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        Activity first = start.waitForActivityWithTimeout(10000);
        assertNotNull("back to the first page", first);
        assertNull(Session.role(context));
        onScreen(first::finish);
    }

    private Activity openApp(Class<? extends Activity> expected) {
        Instrumentation.ActivityMonitor monitor =
                instrumentation.addMonitor(expected.getName(), null, false);
        context.startActivity(new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        Activity screen = monitor.waitForActivityWithTimeout(12000);
        assertNotNull(expected.getSimpleName() + " did not open", screen);
        return screen;
    }

    /** What an earlier run on the same local database left behind. */
    private static void removeProducts() throws Exception {
        for (DocumentSnapshot old : await(PharmacyStore.products().get(Source.SERVER))) {
            await(PharmacyStore.deleteProduct(old.getId()));
        }
    }

    private static Product product(String name) throws Exception {
        for (DocumentSnapshot document : await(PharmacyStore.products().get(Source.SERVER))) {
            if (name.equals(document.getString("name"))) {
                return PharmacyStore.toProduct(document);
            }
        }
        throw new AssertionError(name);
    }

    private static void logIn(String account) throws Exception {
        await(FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(account + "@test.local", "local-test"));
    }

    private static <T> T await(Task<T> task) throws Exception {
        return Tasks.await(task, 20, TimeUnit.SECONDS);
    }

    /** What went wrong; null if nothing did. */
    private static Exception failure(Task<?> task) throws Exception {
        try {
            await(task);
            return null;
        } catch (ExecutionException e) {
            return (Exception) e.getCause();
        }
    }

    /** Writes past the rules, like the Firebase console does. */
    private static void save(String path, String fields) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(
                "http://" + HOST + ":8787/v1/" + DOCUMENTS + ":commit").openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Authorization", "Bearer owner");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        try (OutputStream out = connection.getOutputStream()) {
            out.write(("{'writes':[{'update':{'name':'" + DOCUMENTS + "/" + path
                    + "','fields':" + fields + "}}]}").replace('\'', '"')
                    .getBytes(StandardCharsets.UTF_8));
        }
        assertEquals(path, 200, connection.getResponseCode());
    }

    private void onScreen(Runnable action) {
        instrumentation.runOnMainSync(action);
    }

    private static String text(Activity activity, int id) {
        TextView view = activity.findViewById(id);
        return view == null ? "" : view.getText().toString();
    }

    private static int count(Activity activity, int id) {
        ViewGroup list = activity.findViewById(id);
        return list == null ? 0 : list.getChildCount();
    }

    interface Check {
        boolean isTrue();
    }

    private void waitUntil(String what, Check check) {
        boolean[] done = new boolean[1];
        for (int i = 0; i < 150; i++) {
            onScreen(() -> done[0] = check.isTrue());
            if (done[0]) {
                return;
            }
            SystemClock.sleep(100);
        }
        assertFalse("Timed out: " + what, true);
    }

    private void shot(String name) throws IOException {
        SystemClock.sleep(500);
        Bitmap picture = instrumentation.getUiAutomation().takeScreenshot();
        if (picture == null) {
            return;
        }
        try (OutputStream out = new FileOutputStream(
                new File(context.getExternalFilesDir(null), name + ".png"))) {
            picture.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
