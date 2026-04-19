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
import java.util.List;

public class HomeFragment extends Fragment {

    private TextView tvBalance, tvMonthlyIncome, tvMonthlyExpense, tvHomePercent;
    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private List<Transaction> transactionList;
    private ProgressBar progressBar, pbHomeDonut;
    private SessionManager sessionManager;
    private TextView tvEmptyState;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        
        sessionManager = new SessionManager(getContext());
        
        tvBalance = view.findViewById(R.id.tv_balance);
        tvMonthlyIncome = view.findViewById(R.id.tv_monthly_income);
        tvMonthlyExpense = view.findViewById(R.id.tv_monthly_expense);
        progressBar = view.findViewById(R.id.progress_bar_home);
        tvEmptyState = view.findViewById(R.id.tv_empty_state);
        pbHomeDonut = view.findViewById(R.id.pb_home_donut);
        tvHomePercent = view.findViewById(R.id.tv_home_percent);
        
        recyclerView = view.findViewById(R.id.recycler_transactions);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        transactionList = new ArrayList<>();
        adapter = new TransactionAdapter(getContext(), transactionList);
        recyclerView.setAdapter(adapter);

        adapter.setOnTransactionLongClickListener(tx -> {
            if (getContext() == null) return;
            new android.app.AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.delete_record))
                .setMessage(getString(R.string.delete_confirm))
                .setPositiveButton(getString(R.string.delete_record), (dialog, which) -> deleteTransaction(tx.getId()))
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
        });

        view.findViewById(R.id.btn_add_tx).setOnClickListener(v -> {
            getActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new MyMoneyFragment())
                .addToBackStack(null)
                .commit();
        });

        view.findViewById(R.id.btn_ledger_history).setOnClickListener(v -> {
            getActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new AnalysisFragment())
                .addToBackStack(null)
                .commit();
        });

        if (sessionManager.isLoggedIn()) {
            fetchTransactions();
        } else {
            tvBalance.setText("₩ 0");
            tvEmptyState.setVisibility(View.VISIBLE);
            tvEmptyState.setText("로그인하여 나의 금전 기록을 관리하세요.");
        }

        return view;
    }

    private void deleteTransaction(String txId) {
        if (getContext() == null) return;
        progressBar.setVisibility(View.VISIBLE);
        String url = getString(R.string.php_server_url);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getString("status").equals("success")) {
                            Toast.makeText(getContext(), getString(R.string.delete_success), Toast.LENGTH_SHORT).show();
                            fetchTransactions(); // Refresh list
                        } else {
                            Toast.makeText(getContext(), json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(getContext(), getString(R.string.error_response), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), getString(R.string.error_network), Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected java.util.Map<String, String> getParams() {
                java.util.Map<String, String> params = new java.util.HashMap<>();
                params.put("action", "delete_tx");
                params.put("tx_id", txId);
                return params;
            }
        };
        Volley.newRequestQueue(getContext()).add(request);
    }

    private void fetchTransactions() {
        if (getContext() == null || !isAdded()) return;
        progressBar.setVisibility(View.VISIBLE);
        String url = getString(R.string.php_server_url) + "?action=get_tx&user_id=" + sessionManager.getUserId();

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        if (jsonObject.getString("status").equals("success")) {
                            
                            // Check if views are still available
                            if (tvBalance == null) return;

                            // 1. Set Present Money
                            String presentMoneyStr = jsonObject.getString("present_money");
                            try {
                                java.math.BigDecimal pm = new java.math.BigDecimal(presentMoneyStr);
                                java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
                                tvBalance.setText("₩ " + df.format(pm));
                            } catch (Exception e) {
                                tvBalance.setText("₩ " + presentMoneyStr);
                            }

                            // Calculate monthly summary
                            java.math.BigDecimal totalIncome = java.math.BigDecimal.ZERO;
                            java.math.BigDecimal totalExpense = java.math.BigDecimal.ZERO;

                            // 2. Set Full Record of All Money
                            JSONArray txArray = jsonObject.getJSONArray("transactions");
                            transactionList.clear();

                            if(txArray.length() == 0) {
                                tvEmptyState.setVisibility(View.VISIBLE);
                                tvEmptyState.setText(getString(R.string.no_recent_history));
                            } else {
                                tvEmptyState.setVisibility(View.GONE);
                                for (int i = 0; i < txArray.length(); i++) {
                                    JSONObject txObj = txArray.getJSONObject(i);
                                    Transaction tx = new Transaction(
                                            txObj.getString("id"),
                                            txObj.getString("type"),
                                            txObj.getString("amount"),
                                            txObj.getString("description"),
                                            txObj.getString("tx_date")
                                    );
                                    transactionList.add(tx);
                                    
                                    try {
                                        java.math.BigDecimal amt = new java.math.BigDecimal(tx.getAmount());
                                        if (tx.getType().equals("income")) {
                                            totalIncome = totalIncome.add(amt);
                                        } else {
                                            totalExpense = totalExpense.add(amt);
                                        }
                                    } catch (Exception e) {}
                                }
                            }
                            java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
                            tvMonthlyIncome.setText("₩ " + df.format(totalIncome));
                            tvMonthlyExpense.setText("₩ " + df.format(totalExpense));

                            // Update Home Donut Chart
                            if (pbHomeDonut != null && tvHomePercent != null) {
                                try {
                                    double income = totalIncome.doubleValue();
                                    double expense = totalExpense.doubleValue();
                                    double total = income + expense;
                                    int percent = 0;
                                    if (total > 0) {
                                        percent = (int) ((expense / total) * 100);
                                    }
                                    pbHomeDonut.setProgress(percent);
                                    tvHomePercent.setText(percent + "%");
                                } catch (Exception e) {
                                    pbHomeDonut.setProgress(0);
                                    tvHomePercent.setText("0%");
                                }
                            }

                            adapter.notifyDataSetChanged();
                        } else {
                            Toast.makeText(getContext(), jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e("HomeFragment", "JSON Parse Error", e);
                        if (getContext() != null) {
                            Toast.makeText(getContext(), getString(R.string.error_response), Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                error -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    Log.e("HomeFragment", "Volley Error", error);
                    String msg = error.toString();
                    if(error.networkResponse != null) msg = "HTTP " + error.networkResponse.statusCode;
                    if (getContext() != null) {
                        Toast.makeText(getContext(), getString(R.string.error_network) + ": " + msg, Toast.LENGTH_LONG).show();
                    }
                }) {
            @Override
            public java.util.Map<String, String> getHeaders() throws com.android.volley.AuthFailureError {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                headers.put("User-Agent", "Mozilla/5.0 (Android)");
                return headers;
            }
        };

        request.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(10000, 1, 1.0f));
        RequestQueue queue = Volley.newRequestQueue(getContext());
        queue.add(request);
    }
}