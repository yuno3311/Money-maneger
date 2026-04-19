package com.yunk.app.moneymanger;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

public class MyMoneyFragment extends Fragment {

    private EditText etAmount, etDesc;
    private TextView tvAmountDisplay;
    private ProgressBar progressBar;
    private SessionManager sessionManager;
    private String currentType = "expense"; 
    private View btnIncome, btnExpense;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_money, container, false);
        
        sessionManager = new SessionManager(getContext());
        etAmount = view.findViewById(R.id.et_amount);
        etDesc = view.findViewById(R.id.et_desc);
        tvAmountDisplay = view.findViewById(R.id.tv_amount_display);
        progressBar = view.findViewById(R.id.progress_bar_money);

        btnIncome = view.findViewById(R.id.btn_cat_income);
        btnExpense = view.findViewById(R.id.btn_cat_expense);
        
        if (btnIncome != null) {
            btnIncome.setOnClickListener(v -> setType("income"));
        }
        if (btnExpense != null) {
            btnExpense.setOnClickListener(v -> setType("expense"));
        }
        
        Button btnSave = view.findViewById(R.id.btn_save);
        TextView btnCancel = view.findViewById(R.id.btn_cancel);

        etAmount.requestFocus();
        
        btnSave.setOnClickListener(v -> submitTransaction(currentType));
        btnCancel.setOnClickListener(v -> getActivity().getSupportFragmentManager().popBackStack());

        if(!sessionManager.isLoggedIn()){
            Toast.makeText(getContext(), getString(R.string.msg_login_first), Toast.LENGTH_LONG).show();
            btnSave.setEnabled(false);
        }

        return view;
    }

    private void setType(String type) {
        this.currentType = type;
        if (type.equals("income")) {
            etAmount.setTextColor(android.graphics.Color.parseColor("#22C55E"));
            if (btnIncome != null) btnIncome.setAlpha(1.0f);
            if (btnExpense != null) btnExpense.setAlpha(0.5f);
        } else {
            etAmount.setTextColor(android.graphics.Color.BLACK);
            if (btnIncome != null) btnIncome.setAlpha(0.5f);
            if (btnExpense != null) btnExpense.setAlpha(1.0f);
        }
    }

    private void submitTransaction(String type) {
        String amount = etAmount.getText().toString().trim();
        String desc = etDesc.getText().toString().trim();

        if (amount.isEmpty() || desc.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.msg_input_all), Toast.LENGTH_SHORT).show();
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
                            Toast.makeText(getContext(), getString(R.string.msg_save_success), Toast.LENGTH_SHORT).show();
                            etAmount.setText("");
                            etDesc.setText("");
                            getActivity().getSupportFragmentManager().beginTransaction()
                                .replace(R.id.fragment_container, new HomeFragment()).commit();
                        } else {
                            Toast.makeText(getContext(), json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(getContext(), getString(R.string.error_response), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), getString(R.string.error_network), Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "add_tx");
                params.put("user_id", sessionManager.getUserId());
                params.put("type", type);
                params.put("amount", amount);
                params.put("description", desc);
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
        Volley.newRequestQueue(getContext()).add(request);
    }
}