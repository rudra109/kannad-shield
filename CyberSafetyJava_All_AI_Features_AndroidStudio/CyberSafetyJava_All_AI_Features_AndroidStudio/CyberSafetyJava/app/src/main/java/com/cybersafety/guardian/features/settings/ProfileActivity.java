package com.cybersafety.guardian.features.settings;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.OnboardingActivity;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class ProfileActivity extends BaseActivity {
    private static final int REQ_CAMERA = 1001;
    private static final int REQ_GALLERY = 1002;

    private SharedPreferences p;
    private EditText name, phone, email, city;
    private ImageView avatar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        p = getSharedPreferences("profile", Context.MODE_PRIVATE);
        render();
    }

    private void render() {
        LinearLayout screen = Ui.screen(this, getString(R.string.profile_title), getString(R.string.profile_sub));
        LinearLayout c = Ui.contentOf(screen);

        // Circular avatar at the top
        avatar = new ImageView(this);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setBackground(Ui.round(0xFFE5ECF5, Ui.dp(this, 50), Ui.DIVIDER, 1));
        avatar.setClipToOutline(true);
        
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(Ui.dp(this, 100), Ui.dp(this, 100));
        avatarParams.gravity = Gravity.CENTER_HORIZONTAL;
        avatarParams.setMargins(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));
        avatar.setLayoutParams(avatarParams);
        c.addView(avatar);

        TextView changeText = Ui.text(this, getString(R.string.profile_change_photo), 14, Ui.PRIMARY, true);
        changeText.setGravity(Gravity.CENTER_HORIZONTAL);
        changeText.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 16));
        c.addView(changeText);

        // Use AlertDialog instead of PopupMenu — more reliable on all devices
        View.OnClickListener selectImageListener = v -> {
            android.util.Log.d("ProfileActivity", "selectImageListener onClick triggered");
            new AlertDialog.Builder(this)
                .setTitle(getString(R.string.profile_change_title))
                .setItems(new String[]{getString(R.string.profile_take_photo), getString(R.string.profile_choose_gallery), getString(R.string.profile_remove_photo)}, (dialog, which) -> {
                    if (which == 0) {
                        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                            requestPermissions(new String[]{Manifest.permission.CAMERA}, 711);
                        } else {
                            launchCamera();
                        }
                    } else if (which == 1) {
                        checkGalleryPermission();
                    } else {
                        File file = new File(getFilesDir(), "profile_pic.jpg");
                        if (file.exists()) {
                            file.delete();
                            Ui.toast(this, getString(R.string.profile_removed_toast));
                            updateProfileImageView();
                        }
                    }
                })
                .show();
        };
        Ui.ripple(avatar);
        avatar.setOnClickListener(selectImageListener);
        Ui.ripple(changeText);
        changeText.setOnClickListener(selectImageListener);

        updateProfileImageView();

        name = Ui.input(this, getString(R.string.profile_name));
        phone = Ui.input(this, getString(R.string.profile_phone));
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        email = Ui.input(this, getString(R.string.profile_email));
        email.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        city = Ui.input(this, getString(R.string.profile_city));

        name.setText(p.getString("name", getString(R.string.profile_demo_user)));
        phone.setText(p.getString("phone", ""));
        email.setText(p.getString("email", ""));
        city.setText(p.getString("city", ""));

        c.addView(name);
        c.addView(phone);
        c.addView(email);
        c.addView(city);

        Button save = Ui.button(this, getString(R.string.profile_save), Ui.PRIMARY);
        save.setOnClickListener(v -> {
            p.edit()
                .putString("name", name.getText().toString().trim())
                .putString("phone", phone.getText().toString().trim())
                .putString("email", email.getText().toString().trim())
                .putString("city", city.getText().toString().trim())
                .apply();
            Ui.toast(this, getString(R.string.profile_saved_toast));
        });
        c.addView(save);

        c.addView(Ui.actionCard(this, "▣", getString(R.string.profile_consent_title), getString(R.string.profile_consent_sub), Ui.SUCCESS, v -> Ui.info(this, getString(R.string.profile_consent_title), getString(R.string.profile_consent_msg))));

        Button delete = Ui.outlineButton(this, getString(R.string.profile_delete), Ui.DANGER);
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle(getString(R.string.profile_delete_title))
            .setMessage(getString(R.string.profile_delete_msg))
            .setNegativeButton(getString(R.string.profile_cancel), null)
            .setPositiveButton(getString(R.string.profile_delete_btn), (d, w) -> {
                p.edit().clear().apply();
                File profilePic = new File(getFilesDir(), "profile_pic.jpg");
                if (profilePic.exists()) {
                    profilePic.delete();
                }
                AppPrefs.setOnboardingDone(this, false);
                startActivity(new Intent(this, OnboardingActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
                finish();
            }).show());
        c.addView(delete);

        setContentView(screen);
    }

    private Uri cameraImageUri;

    private void updateProfileImageView() {
        File file = new File(getFilesDir(), "profile_pic.jpg");
        android.util.Log.d("ProfileActivity", "updateProfileImageView called. File exists: " + file.exists() + " (size: " + file.length() + ")");
        if (file.exists() && file.length() > 0) {
            avatar.setImageURI(null);
            android.graphics.Bitmap bmp = Ui.decodeSampledBitmapFromFile(file.getAbsolutePath(), 256, 256);
            if (bmp != null) {
                android.util.Log.d("ProfileActivity", "Successfully decoded profile pic bitmap. Width: " + bmp.getWidth() + ", Height: " + bmp.getHeight());
                avatar.setImageBitmap(Ui.circle(bmp));
            } else {
                android.util.Log.e("ProfileActivity", "Failed to decode profile pic bitmap (returned null)");
                avatar.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            avatar.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }

    private void checkGalleryPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_MEDIA_IMAGES}, 712);
            } else {
                launchGallery();
            }
        } else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 712);
            } else {
                launchGallery();
            }
        }
    }

    private void launchCamera() {
        try {
            android.util.Log.d("ProfileActivity", "launchCamera called");
            // Insert into MediaStore and use that content URI — compatible with all API levels in this project
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.TITLE, "CyberShield Profile Photo");
            values.put(MediaStore.Images.Media.DESCRIPTION, "Profile photo taken in-app");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cameraImageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            android.util.Log.d("ProfileActivity", "Camera MediaStore URI: " + cameraImageUri);
            if (cameraImageUri == null) {
                Ui.toast(this, getString(R.string.profile_cam_err1));
                return;
            }
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);
            startActivityForResult(intent, REQ_CAMERA);
        } catch (Exception e) {
            android.util.Log.e("ProfileActivity", "Camera launch error", e);
            Ui.toast(this, String.format(getString(R.string.profile_cam_err2), e.getMessage()));
        }
    }

    private void launchGallery() {
        try {
            android.util.Log.d("ProfileActivity", "launchGallery called");
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(intent, REQ_GALLERY);
        } catch (Exception e) {
            android.util.Log.e("ProfileActivity", "Gallery launch error", e);
            Ui.toast(this, String.format(getString(R.string.profile_gal_err), e.getMessage()));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        android.util.Log.d("ProfileActivity", "onActivityResult: requestCode=" + requestCode + ", resultCode=" + resultCode);
        if (resultCode == RESULT_OK) {
            if (requestCode == REQ_CAMERA) {
                android.util.Log.d("ProfileActivity", "Camera returned OK. Uri: " + cameraImageUri);
                if (cameraImageUri != null) {
                    saveProfileImage(cameraImageUri);
                }
            } else if (requestCode == REQ_GALLERY && data != null && data.getData() != null) {
                android.util.Log.d("ProfileActivity", "Gallery returned OK. Uri: " + data.getData());
                saveProfileImage(data.getData());
            }
        } else {
            android.util.Log.w("ProfileActivity", "onActivityResult returned non-OK result code: " + resultCode);
        }
    }

    private void saveProfileImage(Uri sourceUri) {
        android.util.Log.d("ProfileActivity", "saveProfileImage starting for Uri: " + sourceUri);
        InputStream in = null;
        OutputStream out = null;
        try {
            in = getContentResolver().openInputStream(sourceUri);
            if (in == null) {
                throw new Exception("Could not open input stream for Uri: " + sourceUri);
            }
            File destFile = new File(getFilesDir(), "profile_pic.jpg");
            out = new FileOutputStream(destFile);
            byte[] buffer = new byte[1024];
            int read;
            int totalBytes = 0;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                totalBytes += read;
            }
            android.util.Log.d("ProfileActivity", "Successfully saved profile_pic.jpg. Total bytes: " + totalBytes);
            Ui.toast(this, getString(R.string.profile_img_ok));
            updateProfileImageView();
        } catch (Exception e) {
            android.util.Log.e("ProfileActivity", "Failed to save profile image", e);
            Ui.toast(this, getString(R.string.profile_img_err));
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
            try { if (out != null) out.close(); } catch (Exception ignored) {}
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 711) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                Ui.toast(this, getString(R.string.profile_perm_cam));
            }
        } else if (requestCode == 712) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchGallery();
            } else {
                Ui.toast(this, getString(R.string.profile_perm_store));
            }
        }
    }
}
