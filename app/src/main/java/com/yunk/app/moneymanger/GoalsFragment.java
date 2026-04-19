package com.yunk.app.moneymanger;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class GoalsFragment extends Fragment {
    private LinearLayout goalsContainer;
    private SessionManager sessionManager;
    private View loadingView;
    private int currentTotalBalance = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_goals, container, false);
        
        sessionManager = new SessionManager(getContext());
        goalsContainer = view.findViewById(R.id.goals_container);
        loadingView = view.findViewById(R.id.loading_goals);
        
        Button btnAddGoal = view.findViewById(R.id.btn_add_goal);
        if (btnAddGoal != null) {
            btnAddGoal.setOnClickListener(v -> showAddGoalDialog());
        }

        fetchCurrentBalanceThenGoals();
        
        return view;
    }

    private void fetchCurrentBalanceThenGoals() {
        if (loadingView != null) loadingView.setVisibility(View.VISIBLE);
        String url = getString(R.string.php_server_url) + "?action=get_tx&user_id=" + sessionManager.getUserId();
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getString("status").equals("success")) {
                            currentTotalBalance = json.getInt("present_money");
                        }
                    } catch (Exception e) {}
                    fetchGoals();
                },
                error -> fetchGoals());
        Volley.newRequestQueue(getContext()).add(request);
    }

    private void showAddGoalDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("새 목표 추가");

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 10);

        final EditText etTitle = new EditText(getContext());
        etTitle.setHint("목표 이름 (예: 새 노트북)");
        layout.addView(etTitle);

        final EditText etTarget = new EditText(getContext());
        etTarget.setHint("목표 금액 (₩)");
        etTarget.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        layout.addView(etTarget);

        builder.setView(layout);

        builder.setPositiveButton("추가", (dialog, which) -> {
            String title = etTitle.getText().toString();
            String target = etTarget.getText().toString();
            if (!title.isEmpty() && !target.isEmpty()) {
                addGoalToServer(title, target);
            }
        });
        builder.setNegativeButton("취소", null);
        builder.show();
    }

    private void addGoalToServer(String title, String target) {
        String url = getString(R.string.php_server_url);
        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    fetchCurrentBalanceThenGoals();
                    Toast.makeText(getContext(), "목표가 추가되었습니다.", Toast.LENGTH_SHORT).show();
                },
                error -> Toast.makeText(getContext(), "오류 발생", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "add_goal");
                params.put("user_id", sessionManager.getUserId());
                params.put("title", title);
                params.put("target_amount", target);
                return params;
            }
        };
        Volley.newRequestQueue(getContext()).add(request);
    }

    private void fetchGoals() {
        if (loadingView != null) loadingView.setVisibility(View.VISIBLE);
        goalsContainer.removeAllViews();
        
        String url = getString(R.string.php_server_url) + "?action=get_goals&user_id=" + sessionManager.getUserId();
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    if (loadingView != null) loadingView.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getString("status").equals("success")) {
                            JSONArray goals = json.getJSONArray("goals");
                            for (int i = 0; i < goals.length(); i++) {
                                JSONObject goal = goals.getJSONObject(i);
                                checkAndAddGoal(goal);
                            }
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                },
                error -> { if (loadingView != null) loadingView.setVisibility(View.GONE); });
        Volley.newRequestQueue(getContext()).add(request);
    }

    private void checkAndAddGoal(JSONObject goalObj) throws Exception {
        String id = goalObj.getString("id");
        String title = goalObj.getString("title");
        int target = goalObj.getInt("target_amount");
        int current = currentTotalBalance;

        if (current >= target) {
            SharedPreferences prefs = getActivity().getSharedPreferences("Settings", Context.MODE_PRIVATE);
            String notifiedKey = "notified_goal_" + id;
            if (prefs.getBoolean("goal_notifications", true) && !prefs.getBoolean(notifiedKey, false)) {
                sendAchievementNotification(title);
                prefs.edit().putBoolean(notifiedKey, true).apply();
            }
            deleteGoalFromServer(id);
        } else {
            addGoalCard(id, title, current, target);
        }
    }

    private void deleteGoalFromServer(String goalId) {
        String url = getString(R.string.php_server_url);
        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {}, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "delete_goal"); 
                params.put("goal_id", goalId);
                return params;
            }
        };
        Volley.newRequestQueue(getContext()).add(request);
    }

    private void sendAchievementNotification(String title) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(getContext(), MainActivity.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_icon)
                .setContentTitle("목표 달성!")
                .setContentText("축하합니다! '" + title + "' 목표를 달성했습니다.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getContext());
        try {
            notificationManager.notify((int) System.currentTimeMillis(), builder.build());
        } catch (SecurityException e) {}
    }

    private void addGoalCard(String id, String title, int current, int target) {
        View card = getLayoutInflater().inflate(R.layout.item_goal, goalsContainer, false);
        TextView tvTitle = card.findViewById(R.id.tv_goal_title);
        TextView tvCurrent = card.findViewById(R.id.tv_goal_current);
        TextView tvTarget = card.findViewById(R.id.tv_goal_target);
        ProgressBar pb = card.findViewById(R.id.pb_goal);
        ProgressBar pbCircular = card.findViewById(R.id.pb_goal_circular);

        tvTitle.setText(title);
        tvCurrent.setText(String.format("₩ %,d", current));
        tvTarget.setText(String.format("₩ %,d", target));
        
        int progress = (int) (((float) current / target) * 100);
        pb.setProgress(progress);
        if (pbCircular != null) pbCircular.setProgress(progress);

        card.setOnLongClickListener(v -> {
            new android.app.AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.delete_record))
                .setMessage(getString(R.string.delete_confirm))
                .setPositiveButton(getString(R.string.save), (dialog, which) -> {
                    deleteGoalFromServer(id);
                    fetchGoals();
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
            return true;
        });

        goalsContainer.addView(card);
    }
}