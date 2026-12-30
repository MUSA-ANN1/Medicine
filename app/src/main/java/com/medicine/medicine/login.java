package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.firestore.Source;

import java.util.Objects;

public class login extends AppCompatActivity {
    public static String kar = "";
    CheckBox c = null;

    @SuppressLint({"MissingInflatedId", "LocalSuppress"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // White status bar icons, because it is dark behind them.
        EdgeToEdge.enable(this, SystemBarStyle.dark(0), SystemBarStyle.light(0, 0x66000000));
        setContentView(R.layout.activity_login);
        SheetLayout sheet = findViewById(R.id.main);
        View content = findViewById(R.id.login_content);
        int bottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(sheet, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            v.setPadding(bars.left, bars.top + Motion.dp(v, 12), bars.right,
                    Math.max(0, keyboard - bars.bottom));
            // The sheet reaches this far below the screen, see the layout.
            content.setPadding(content.getPaddingLeft(), content.getPaddingTop(),
                    content.getPaddingRight(), bottom + bars.bottom + Motion.dp(v, 48));
            return insets;
        });
        sheet.setListener(new SheetLayout.Listener() {
            @Override
            public void onMoved(float progress) {
                MainActivity.showBehind(progress);
            }

            @Override
            public void onClosed() {
                finish();
                overridePendingTransition(0, 0);
            }
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                sheet.close();
            }
        });
        findViewById(R.id.login_close).setOnClickListener(v -> sheet.close());
        TextWatcher filled = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateConfirm();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        EditText password = findViewById(R.id.passEditText);
        password.addTextChangedListener(filled);
        ((EditText) findViewById(R.id.emailEditText)).addTextChangedListener(filled);
        password.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE && findViewById(R.id.button).isEnabled()) {
                acyl(v);
            }
            return false;
        });
        updateConfirm();
        sheet.open(savedInstanceState == null);

        c = findViewById(R.id.checkBox);
        c.setOnCheckedChangeListener((view, checked) -> showSignUp());
        showSignUp();
        findViewById(R.id.forgot_password).setOnClickListener(v -> Passwords.forgot(this,
                ((EditText) findViewById(R.id.emailEditText)).getText().toString().trim()));


        if (!Objects.equals(kar, "l")) {
            findViewById(R.id.checkBox_row).setVisibility(View.GONE);
        }

        int gok = ContextCompat.getColor(this, R.color.main_blue);
        int seri = ContextCompat.getColor(this, R.color.text_grey);

        TextInputEditText editText = findViewById(R.id.passEditText);
        TextInputLayout text = findViewById(R.id.TextInputLayout);

        editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    text.setStartIconTintList(ColorStateList.valueOf(gok));
                } else {
                    text.setStartIconTintList(ColorStateList.valueOf(seri));
                }

            }
        });

        TextInputEditText editText1 = findViewById(R.id.emailEditText);
        TextInputLayout text1 = findViewById(R.id.TextInputLayout2);

        editText1.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    text1.setStartIconTintList(ColorStateList.valueOf(gok));
                } else {
                    text1.setStartIconTintList(ColorStateList.valueOf(seri));
                }

            }
        });
    }

    /** Pharmacies and admins get their account from the ultra admin. */
    private void showSignUp() {
        Role role = Role.forLogin(kar, c.isChecked());
        findViewById(R.id.sign_up).setVisibility(
                role == Role.DOCTOR || role == Role.USER ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.textView2)).setText(role.title);
        ((ImageView) findViewById(R.id.login_icon)).setImageResource(
                role == Role.PHARMACY ? R.drawable.pharmacy
                        : role == Role.USER ? R.drawable.profile : R.drawable.gosh_logo);
    }

    public void acyl(View v) {
        enter(false);
    }

    public void signUp(View v) {
        enter(true);
    }

    private void enter(boolean newAccount) {
        Role role = Role.forLogin(kar, c.isChecked());
        TextInputEditText email = findViewById(R.id.emailEditText);
        TextInputEditText pass = findViewById(R.id.passEditText);
        String emailText = email.getText().toString().trim();
        String passText = pass.getText().toString();
        if (emailText.isEmpty() || passText.isEmpty()) {
            message("Email we paroly giriziň!");
            return;
        }

        if (newAccount) {
            repeatPassword(passText, () -> signIn(FirebaseAuth.getInstance()
                    .createUserWithEmailAndPassword(emailText, passText), role));
        } else {
            signIn(FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(emailText, passText), role);
        }
    }

    /** A typo in a new password would lock its owner out, so it is asked for twice. */
    AlertDialog repeatPassword(String password, Runnable onMatch) {
        View form = getLayoutInflater().inflate(R.layout.dialog_password, null);
        EditText input = form.findViewById(R.id.input_password);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle("Paroly gaýtalaň")
                        .setView(form)
                        .setPositiveButton("Hasap aç", null)
                        .setNegativeButton("Goýbolsun", null)
                        .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (input.getText().toString().equals(password)) {
                dialog.dismiss();
                onMatch.run();
            } else {
                input.setError("Parollar gabat gelenok");
            }
        });
        return dialog;
    }

    /** The check mark lights up once there is something to send. */
    private void updateConfirm() {
        boolean filled = ((EditText) findViewById(R.id.emailEditText)).length() > 0
                && ((EditText) findViewById(R.id.passEditText)).length() > 0;
        findViewById(R.id.login_confirm).setEnabled(
                filled && findViewById(R.id.button).isEnabled());
    }

    private void setBusy(boolean busy) {
        ((TextView) findViewById(R.id.button)).setText(busy ? "Garaşyň..." : "Girmek");
        findViewById(R.id.button).setEnabled(!busy);
        findViewById(R.id.sign_up).setEnabled(!busy);
        updateConfirm();
    }

    private void signIn(Task<AuthResult> signingIn, Role role) {
        setBusy(true);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        signingIn.onSuccessTask(result -> PrescriptionStore.grantedRole(result.getUser().getUid(), role))
                .addOnCompleteListener(this, task -> {
                    setBusy(false);
                    if (task.isSuccessful() && task.getResult() != null) {
                        open(task.getResult());
                        return;
                    }
                    if (task.isSuccessful() && role == Role.DOCTOR) {
                        checkRequest();
                        return;
                    }
                    auth.signOut();
                    if (task.isSuccessful()) {
                        message("Bu hasabyň \"" + role.title + "\" rugsady ýok!");
                    } else if (task.getException() instanceof FirebaseAuthWeakPasswordException) {
                        message("Parol azyndan 6 belgi bolmaly!");
                    } else if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                        message("Bu email bilen hasap eýýäm bar!");
                    } else if (task.getException() instanceof FirebaseAuthInvalidCredentialsException
                            || task.getException() instanceof FirebaseAuthInvalidUserException) {
                        Motion.shake(findViewById(R.id.TextInputLayout));
                        message("Email ýa-da parol nädogry!");
                    } else {
                        Log.w("login", "Sign-in failed", task.getException());
                        message("Birikip bolmady, täzeden synanyşyň!");
                    }
                });
    }

    /** For a doctor who is not approved yet; it stays signed in only while asking. */
    private void checkRequest() {
        setBusy(true);
        AdminStore.ownRequest().get(Source.SERVER).addOnCompleteListener(this, task -> {
            setBusy(false);
            if (task.isSuccessful() && !task.getResult().exists()) {
                askName(this::sendRequest);
                return;
            }
            FirebaseAuth.getInstance().signOut();
            message(task.isSuccessful()
                    ? "Arzaňyz iberildi. Administratoryň jogabyna garaşyň."
                    : "Birikip bolmady, täzeden synanyşyň!");
        });
    }

    interface OnName {
        void send(String name);
    }

    AlertDialog askName(OnName listener) {
        View form = getLayoutInflater().inflate(R.layout.dialog_name, null);
        EditText input = form.findViewById(R.id.input_full_name);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle("Rugsat gerek")
                        .setMessage("Adyňyzy ýazyp, administratora arza iberiň.")
                        .setView(form)
                        .setPositiveButton("Arza iber", null)
                        .setNegativeButton("Goýbolsun", (d, which) -> d.cancel())
                        .setOnCancelListener(d -> FirebaseAuth.getInstance().signOut())
                        .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("Adyňyzy ýazyň");
            } else {
                dialog.dismiss();
                listener.send(name);
            }
        });
        return dialog;
    }

    private void sendRequest(String name) {
        setBusy(true);
        AdminStore.request(name).addOnCompleteListener(this, task -> {
            setBusy(false);
            FirebaseAuth.getInstance().signOut();
            if (!task.isSuccessful()) {
                Log.w("login", "Request failed", task.getException());
            }
            message(task.isSuccessful()
                    ? "Arzaňyz iberildi. Administratoryň jogabyna garaşyň."
                    : "Arza iberilmedi, täzeden synanyşyň!");
        });
    }

    void open(Role role) {
        // This screen stays behind the next one, so Back must not find the password still there.
        ((TextInputEditText) findViewById(R.id.passEditText)).setText("");
        if (role == Role.DOCTOR) {
            startActivity(new Intent(login.this, ManActivity.class));
        } else if (role == Role.PHARMACY) {
            startActivity(new Intent(login.this, PharmacyActivity.class));
        } else if (role == Role.USER) {
            startActivity(new Intent(login.this, UserActivity.class));
        } else {
            startActivity(new Intent(login.this,
                    role == Role.ULTRA ? UltraActivity.class : AdminActivity.class));
        }
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}