/* Copyright 2012 Michael Haar

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/

package de.baarflieger.mobilewebcam;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.OnSharedPreferenceChangeListener;
import android.net.Uri;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceActivity;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class FTPSettings extends PreferenceActivity implements OnSharedPreferenceChangeListener
{
	private static final int REQUEST_PICK_KEY_FILE = 2001;

	@Override
	public void onCreate(Bundle savedInstanceState)
	{
		super.onCreate(savedInstanceState);

		getPreferenceManager().setSharedPreferencesName(MobileWebCam.SHARED_PREFS_NAME);
		this.addPreferencesFromResource(R.layout.ftpserversettings);
		getPreferenceManager().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);

		setupKeyPickerPreference();
		updateUIForProtocol();
	}

	private void setupKeyPickerPreference()
	{
		Preference keyPref = findPreference("sftp_key_path");
		if (keyPref != null)
		{
			updateKeyPrefSummary(keyPref);

			keyPref.setOnPreferenceClickListener(preference -> {
				SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
				String currentPath = prefs.getString("sftp_key_path", "");

				if (currentPath != null && !currentPath.trim().isEmpty() && new File(currentPath).exists())
				{
					new AlertDialog.Builder(FTPSettings.this)
						.setTitle("SSH Private Key")
						.setMessage("Currently configured:\n" + currentPath)
						.setPositiveButton("Select New Key", (dialog, which) -> openFilePicker())
						.setNegativeButton("Remove Key", (dialog, which) -> removeKeyFile())
						.setNeutralButton("Cancel", null)
						.show();
				}
				else
				{
					openFilePicker();
				}
				return true;
			});
		}
	}

	private void openFilePicker()
	{
		Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
		intent.setType("*/*");
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		try
		{
			startActivityForResult(Intent.createChooser(intent, "Select SSH Private Key"), REQUEST_PICK_KEY_FILE);
		}
		catch (Exception e)
		{
			Toast.makeText(this, "No file manager found: " + e.getMessage(), Toast.LENGTH_LONG).show();
		}
	}

	private void removeKeyFile()
	{
		SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
		String currentPath = prefs.getString("sftp_key_path", "");
		if (currentPath != null && !currentPath.isEmpty())
		{
			File file = new File(currentPath);
			if (file.exists() && file.getAbsolutePath().contains(getFilesDir().getAbsolutePath()))
			{
				file.delete();
			}
		}
		prefs.edit().putString("sftp_key_path", "").apply();
		Preference keyPref = findPreference("sftp_key_path");
		if (keyPref != null)
		{
			updateKeyPrefSummary(keyPref);
		}
		Toast.makeText(this, "Key file removed.", Toast.LENGTH_SHORT).show();
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data)
	{
		super.onActivityResult(requestCode, resultCode, data);

		if (requestCode == REQUEST_PICK_KEY_FILE && resultCode == RESULT_OK && data != null && data.getData() != null)
		{
			Uri uri = data.getData();
			try
			{
				File destFile = new File(getFilesDir(), "sftp_private_key");
				try (InputStream is = getContentResolver().openInputStream(uri);
					 FileOutputStream fos = new FileOutputStream(destFile))
				{
					byte[] buffer = new byte[4096];
					int bytesRead;
					while ((bytesRead = is.read(buffer)) != -1)
					{
						fos.write(buffer, 0, bytesRead);
					}
				}

				SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
				prefs.edit().putString("sftp_key_path", destFile.getAbsolutePath()).commit();

				Preference keyPref = findPreference("sftp_key_path");
				if (keyPref != null)
				{
					updateKeyPrefSummary(keyPref);
				}

				Toast.makeText(this, "Key file imported successfully!", Toast.LENGTH_SHORT).show();
			}
			catch (Exception e)
			{
				Toast.makeText(this, "Failed to import key file: " + e.getMessage(), Toast.LENGTH_LONG).show();
				Log.e("MobileWebCam", "Error importing key file", e);
			}
		}
	}

	private void updateKeyPrefSummary(Preference keyPref)
	{
		SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
		String path = prefs.getString("sftp_key_path", "");
		if (path != null && !path.trim().isEmpty() && new File(path).exists())
		{
			keyPref.setSummary("Configured: " + path);
		}
		else
		{
			keyPref.setSummary(R.string.sftp_key_summary);
		}
	}

	public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key)
	{
		if ("ftp_protocol".equals(key))
		{
			String protocol = sharedPreferences.getString("ftp_protocol", "FTP");
			String currentPort = sharedPreferences.getString("ftp_port", "21");
			if ("SFTP".equals(protocol) && "21".equals(currentPort))
			{
				sharedPreferences.edit().putString("ftp_port", "22").apply();
			}
			else if ("FTP".equals(protocol) && "22".equals(currentPort))
			{
				sharedPreferences.edit().putString("ftp_port", "21").apply();
			}
			updateUIForProtocol();
		}

		if ("ftp_keep_open".equals(key) || "ftp_protocol".equals(key) || "ftpserver_url".equals(key))
		{
			if (UploadFTPPhoto.FTPConnection.client != null)
			{
				try
				{
					UploadFTPPhoto.FTPConnection.client.abort();
					UploadFTPPhoto.FTPConnection.client.disconnect();
				}
				catch (IOException e)
				{
					e.printStackTrace();
				}
				UploadFTPPhoto.FTPConnection.client = null;
			}
			UploadFTPPhoto.FTPConnection.sftpSession = null;
			UploadFTPPhoto.FTPConnection.sftpChannel = null;
		}
	}

	private void updateUIForProtocol()
	{
		SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
		String protocol = prefs.getString("ftp_protocol", "FTP");
		Preference passivePref = findPreference("cam_passiveftp");
		if (passivePref != null)
		{
			passivePref.setEnabled("FTP".equals(protocol));
		}
	}

	@Override
	protected void onDestroy()
	{
		getPreferenceManager().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
		super.onDestroy();
	}

	@Override
	protected void onResume()
	{
		super.onResume();

		MobileWebCam.gInSettings = true;
		updateUIForProtocol();
	}

	public void onPause()
	{
		super.onPause();

		MobileWebCam.gInSettings = false;
	}
}
