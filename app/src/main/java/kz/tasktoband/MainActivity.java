package kz.tasktoband;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final String CHANNEL_ID = "task_messages";
    private static final int NOTIFICATION_PERMISSION_REQUEST = 4101;
    private EditText taskInput;
    private NotificationManager notificationManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
        buildScreen();
    }

    private void buildScreen() {
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(24), pad, pad);
        root.setBackgroundColor(Color.rgb(248, 249, 251));

        TextView title = new TextView(this);
        title.setText("Мои дела");
        title.setTextColor(Color.rgb(25, 35, 50));
        title.setTextSize(27);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView hint = new TextView(this);
        hint.setText("Введите дела — каждое с новой строки. После отправки каждое дело появится отдельным уведомлением.");
        hint.setTextColor(Color.rgb(90, 100, 115));
        hint.setTextSize(15);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(10);
        root.addView(hint, hintParams);

        taskInput = new EditText(this);
        taskInput.setGravity(Gravity.TOP | Gravity.START);
        taskInput.setTextSize(17);
        taskInput.setTextColor(Color.rgb(30, 40, 55));
        taskInput.setHint("Например:\nКупить продукты\nПозвонить электрику\nЗабрать посылку");
        taskInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        taskInput.setFilters(new InputFilter[]{new InputFilter.AllCaps()});
        taskInput.setSingleLine(false);
        taskInput.setMinLines(8);
        taskInput.setPadding(dp(14), dp(14), dp(14), dp(14));
        taskInput.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        editParams.topMargin = dp(18);
        editParams.bottomMargin = dp(18);
        root.addView(taskInput, editParams);

        Button sendButton = new Button(this);
        sendButton.setText("Отправить на браслет");
        sendButton.setTextSize(16);
        sendButton.setAllCaps(false);
        sendButton.setOnClickListener(v -> sendTasks());
        root.addView(sendButton, new LinearLayout.LayoutParams(-1, dp(54)));

        Button clearButton = new Button(this);
        clearButton.setText("Очистить список");
        clearButton.setTextSize(16);
        clearButton.setAllCaps(false);
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(-1, dp(54));
        clearParams.topMargin = dp(10);
        root.addView(clearButton, clearParams);
        clearButton.setOnClickListener(v -> taskInput.setText(""));

        TextView footnote = new TextView(this);
        footnote.setText("Очистка удаляет только текст здесь. Уже отправленные уведомления остаются на телефоне и браслете.");
        footnote.setTextColor(Color.rgb(110, 118, 130));
        footnote.setTextSize(12);
        LinearLayout.LayoutParams footParams = new LinearLayout.LayoutParams(-1, -2);
        footParams.topMargin = dp(12);
        root.addView(footnote, footParams);

        setContentView(root);
    }

    private void sendTasks() {
        List<String> tasks = parseTasks(taskInput.getText().toString());
        if (tasks.isEmpty()) {
            Toast.makeText(this, "Сначала введите хотя бы одно дело", Toast.LENGTH_SHORT).show();
            return;
        }

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_REQUEST);
            return;
        }
        publishTasks(tasks);
    }

    private List<String> parseTasks(String raw) {
        List<String> tasks = new ArrayList<>();
        String[] lines = raw.split("\\r?\\n");
        for (String line : lines) {
            String task = line.trim();
            if (!task.isEmpty()) tasks.add(task);
        }
        return tasks;
    }

    private void publishTasks(List<String> tasks) {
        int nextId = getSharedPreferences("settings", MODE_PRIVATE).getInt("next_notification_id", 1000);
        for (String task : tasks) {
            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= 26) {
                builder = new Notification.Builder(this, CHANNEL_ID);
            } else {
                builder = new Notification.Builder(this);
            }
            Notification notification = builder
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Мои дела")
                    .setContentText(task)
                    .setStyle(new Notification.BigTextStyle().bigText(task))
                    .setAutoCancel(true)
                    .setCategory(Notification.CATEGORY_REMINDER)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .build();
            notificationManager.notify(nextId, notification);
            nextId++;
        }
        getSharedPreferences("settings", MODE_PRIVATE).edit().putInt("next_notification_id", nextId).apply();
        Toast.makeText(this, "Отправлено уведомлений: " + tasks.size(), Toast.LENGTH_SHORT).show();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Дела из приложения",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Отдельные уведомления для каждого дела");
            channel.enableVibration(true);
            notificationManager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                publishTasks(parseTasks(taskInput.getText().toString()));
            } else {
                Toast.makeText(this, "Разрешите уведомления, чтобы отправлять дела на браслет", Toast.LENGTH_LONG).show();
            }
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}

