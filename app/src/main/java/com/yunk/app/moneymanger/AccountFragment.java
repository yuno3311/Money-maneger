package com.yunk.app.moneymanger;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

public class AccountFragment extends Fragment {

    private static final int RC_SIGN_IN = 9001;
    private SessionManager sessionManager;
    private LinearLayout layoutLogin, layoutProfile;
    private EditText etUser, etPass;
    private ProgressBar progressBar;
    private TextView tvProfileName;
    private GoogleSignInClient mGoogleSignInClient;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account, container, false);
        
        sessionManager = new SessionManager(getContext());
        
        layoutLogin = view.findViewById(R.id.layout_login_form);
        layoutProfile = view.findViewById(R.id.layout_profile);
        
        etUser = view.findViewById(R.id.et_user);
        etPass = view.findViewById(R.id.et_pass);
        progressBar = view.findViewById(R.id.progress_bar_auth);
        tvProfileName = view.findViewById(R.id.tv_profile_name);

        // Configure Google Sign-In
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);

        view.findViewById(R.id.btn_google_sign_in).setOnClickListener(v -> signInWithGoogle());

        view.findViewById(R.id.btn_login).setOnClickListener(v -> authenticate("login"));
        view.findViewById(R.id.btn_register).setOnClickListener(v -> authenticate("register"));
        view.findViewById(R.id.btn_logout).setOnClickListener(v -> {
            // Logout from SessionManager
            sessionManager.logoutUser();
            
            // Logout from Google to allow account switching next time
            mGoogleSignInClient.signOut().addOnCompleteListener(requireActivity(), task -> {
                ((MainActivity)getActivity()).updateDrawerHeader();
                updateUI();
                Toast.makeText(getContext(), "로그아웃 되었습니다.", Toast.LENGTH_SHORT).show();
            });
        });

        updateUI();
        return view;
    }

    private void signInWithGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) {
                    firebaseAuthWithGoogle(account);
                }
            } catch (ApiException e) {
                int statusCode = e.getStatusCode();
                Log.w("GoogleSignIn", "Google sign in failed. Code: " + statusCode, e);
                Toast.makeText(getContext(), "Google Sign In Failed. Code: " + statusCode, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(GoogleSignInAccount acct) {
        progressBar.setVisibility(View.VISIBLE);
        String url = getString(R.string.php_server_url);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getString("status").equals("success")) {
                            sessionManager.createLoginSession(json.getString("user_id"), json.getString("username"));
                            ((MainActivity)getActivity()).updateDrawerHeader();
                            Toast.makeText(getContext(), "Google 로그인 성공!", Toast.LENGTH_SHORT).show();
                            updateUI();
                        } else {
                            Toast.makeText(getContext(), json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(getContext(), "JSON Parsing Error", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Network Error", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "google_login");
                params.put("email", acct.getEmail());
                params.put("google_id", acct.getId());
                params.put("name", acct.getDisplayName());
                return params;
            }
        };
        Volley.newRequestQueue(getContext()).add(request);
    }

    private void updateUI() {
        if (sessionManager.isLoggedIn()) {
            layoutLogin.setVisibility(View.GONE);
            layoutProfile.setVisibility(View.VISIBLE);
            tvProfileName.setText(sessionManager.getUsername());
        } else {
            layoutLogin.setVisibility(View.VISIBLE);
            layoutProfile.setVisibility(View.GONE);
            etUser.setText("");
            etPass.setText("");
        }
    }

    private void authenticate(String action) {
        String u = etUser.getText().toString().trim();
        String p = etPass.getText().toString().trim();

        if (u.isEmpty() || p.isEmpty()) {
            Toast.makeText(getContext(), "아이디와 비밀번호를 모두 입력하세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        String url = getString(R.string.php_server_url);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getString("status").equals("success")) {
                            if (action.equals("login")) {
                                sessionManager.createLoginSession(json.getString("user_id"), json.getString("username"));
                                ((MainActivity)getActivity()).updateDrawerHeader();
                                Toast.makeText(getContext(), "환영합니다!", Toast.LENGTH_SHORT).show();
                                updateUI();
                            } else {
                                Toast.makeText(getContext(), "회원가입 완료! 이제 로그인해주세요.", Toast.LENGTH_LONG).show();
                                etPass.setText(""); // clear pass for safety
                            }
                        } else {
                            Toast.makeText(getContext(), json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(getContext(), "서버 응답을 분석할 수 없습니다.", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    String msg = error.toString();
                    if(error.networkResponse != null) msg = "HTTP " + error.networkResponse.statusCode;
                    Toast.makeText(getContext(), "네트워크 연결 실패: " + msg, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", action);
                params.put("username", u);
                params.put("password", p);
                return params;
            }

            @Override
            public Map<String, String> getHeaders() throws com.android.volley.AuthFailureError {
                Map<String, String> headers = new HashMap<>();
                headers.put("User-Agent", "Mozilla/5.0 (Android)");
                return headers;
            }
        };

        request.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(10000, 1, 1.0f));
        RequestQueue queue = Volley.newRequestQueue(getContext());
        queue.add(request);
    }
}