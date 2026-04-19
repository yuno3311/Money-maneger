package com.yunk.app.moneymanger;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalysisFragment extends Fragment {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private List<Transaction> transactionList;
    private SessionManager sessionManager;
    private View loadingView;

    private TextView tvDateLabel, tvBudgetText, tvPercent;
    private ProgressBar pbBudget, pbDonut;
    private java.util.Calendar currentCalendar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analysis, container, false);
        
        sessionManager = new SessionManager(getContext());
        recyclerView = view.findViewById(R.id.recycler_analysis);
        loadingView = view.findViewById(R.id.loading_analysis);
        tvDateLabel = view.findViewById(R.id.tv_analysis_date);
        tvBudgetText = view.findViewById(R.id.tv_budget_text);
        pbBudget = view.findViewById(R.id.pb_analysis_budget);
        pbDonut = view.findViewById(R.id.pb_analysis_donut);
        tvPercent = view.findViewById(R.id.tv_analysis_percent);
        
        currentCalendar = java.util.Calendar.getInstance();

        view.findViewById(R.id.btn_prev_month).setOnClickListener(v -> {
            currentCalendar.add(java.util.Calendar.MONTH, -1);
            updateUI();
        });
        view.findViewById(R.id.btn_next_month).setOnClickListener(v -> {
            currentCalendar.add(java.util.Calendar.MONTH, 1);
            updateUI();
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        transactionList = new ArrayList<>();
        adapter = new TransactionAdapter(getContext(), transactionList);
        recyclerView.setAdapter(adapter);

        adapter.setOnTransactionLongClickListener(tx -> {
            new android.app.AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.delete_record))
                .setMessage(getString(R.string.delete_confirm))
                .setPositiveButton(getString(R.string.save), (dialog, which) -> deleteTransaction(tx.getId()))
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
        });

        updateUI();
        
        return view;
    }

    private void updateUI() {
        int year = currentCalendar.get(java.util.Calendar.YEAR);
        int month = currentCalendar.get(java.util.Calendar.MONTH) + 1;
        if (tvDateLabel != null) {
            tvDateLabel.setText(year + "년 " + month + "월");
        }
        if (sessionManager.isLoggedIn()) {
            fetchAnalysisData(year, month);
        }
    }

    private void deleteTransaction(String txId) {
        if (loadingView != null) loadingView.setVisibility(View.VISIBLE);
        String url = getString(R.string.php_server_url);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    if (loadingView != null) loadingView.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getString("status").equals("success")) {
                            Toast.makeText(getContext(), getString(R.string.delete_success), Toast.LENGTH_SHORT).show();
                            updateUI(); 
                        }
                    } catch (Exception e) {}
                },
                error -> {
                    if (loadingView != null) loadingView.setVisibility(View.GONE);
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "delete_tx");
                params.put("tx_id", txId);
                return params;
            }
        };
        Volley.newRequestQueue(getContext()).add(request);
    }

    private void fetchAnalysisData(int year, int month) {
        if (loadingView != null) loadingView.setVisibility(View.VISIBLE);
        String url = getString(R.string.php_server_url) + "?action=get_tx&user_id=" + sessionManager.getUserId();
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    if (loadingView != null) loadingView.setVisibility(View.GONE);
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        if (jsonObject.getString("status").equals("success")) {
                            JSONArray txArray = jsonObject.getJSONArray("transactions");
                            transactionList.clear();
                            java.math.BigDecimal monthlyExpense = java.math.BigDecimal.ZERO;
                            java.math.BigDecimal monthlyIncome = java.math.BigDecimal.ZERO;
                            String monthStr = String.format("%04d-%02d", year, month);

                            for (int i = 0; i < txArray.length(); i++) {
                                JSONObject txObj = txArray.getJSONObject(i);
                                String date = txObj.getString("tx_date");
                                if (date.startsWith(monthStr)) {
                                    java.math.BigDecimal amt = new java.math.BigDecimal(txObj.getString("amount"));
                                    if (txObj.getString("type").equals("expense")) {
                                        transactionList.add(new Transaction(
                                                txObj.getString("id"),
                                                txObj.getString("type"),
                                                txObj.getString("amount"),
                                                txObj.getString("description"),
                                                date
                                        ));
                                        monthlyExpense = monthlyExpense.add(amt);
                                    } else {
                                        monthlyIncome = monthlyIncome.add(amt);
                                    }
                                }
                            }
                            adapter.notifyDataSetChanged();
                            
                            java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
                            if (tvBudgetText != null) {
                                tvBudgetText.setText("₩ " + df.format(monthlyExpense));
                            }

                            // Update Charts
                            if (pbDonut != null && tvPercent != null) {
                                try {
                                    double expense = monthlyExpense.doubleValue();
                                    double income = monthlyIncome.doubleValue();
                                    double total = expense + income;
                                    
                                    int percent = 0;
                                    if (total > 0) {
                                        percent = (int) ((expense / total) * 100);
                                    }
                                    
                                    pbDonut.setProgress(percent);
                                    tvPercent.setText(percent + "%");
                                } catch (Exception e) {
                                    pbDonut.setProgress(0);
                                    tvPercent.setText("0%");
                                }
                            }

                            if (pbBudget != null) {
                                // Simple logic: assume 1,000,000 budget for visualization
                                try {
                                    double dVal = monthlyExpense.doubleValue();
                                    int progress = (int)((dVal / 1000000.0) * 100);
                                    pbBudget.setProgress(Math.min(progress, 100));
                                } catch (Exception e) {
                                    pbBudget.setProgress(100);
                                }
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> {
                    if (loadingView != null) loadingView.setVisibility(View.GONE);
                });
        Volley.newRequestQueue(getContext()).add(request);
    }
}