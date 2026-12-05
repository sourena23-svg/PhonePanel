
private class PairTask extends AsyncTask<Void, Void, String> {
    private final AlertDialog dialog;
    private final String host;
    private final int port;
    private final String code;
    private String sessionToken;

    PairTask(AlertDialog dialog, String host, int port, String code) {
        this.dialog = dialog;
        this.host = host;
        this.port = port;
        this.code = code;
    }

    @Override
    protected String doInBackground(Void... params) {
        HttpURLConnection connection = null;

        try {
            URL pairUrl = new URL(
                "http://" + host + ":" + port + "/api/pair"
            );

            connection = (HttpURLConnection) pairUrl.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.setDoOutput(true);
            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=utf-8"
            );

            JSONObject request = new JSONObject();
            request.put("code", code);

            byte[] data = request.toString().getBytes("UTF-8");

            OutputStream output = connection.getOutputStream();
            output.write(data);
            output.flush();
            output.close();

            int response = connection.getResponseCode();

            InputStream stream = response >= 200 && response < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

            String responseText = readStream(stream);
            connection.disconnect();
            connection = null;

            if (response != 200)
                return "Pairing failed (HTTP " + response + ")";

            JSONObject result = new JSONObject(responseText);
            sessionToken = result.optString("token", "");

            if (sessionToken.length() == 0)
                return "Windows did not return a session token";

            URL testUrl = new URL(
                "http://" + host + ":" + port + "/api/status"
            );

            connection = (HttpURLConnection) testUrl.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.setRequestProperty(
                "Authorization",
                "Bearer " + sessionToken
            );

            int testResponse = connection.getResponseCode();

            if (testResponse != 200)
                return "Pairing succeeded, but connection test failed (HTTP "
                    + testResponse + ")";

            return null;

        } catch (Exception ex) {
            return "Connection error: " + ex.getMessage();
        } finally {
            if (connection != null)
                connection.disconnect();
        }
    }

    private String readStream(InputStream stream) throws Exception {
        if (stream == null) return "";

        BufferedReader reader = new BufferedReader(
            new InputStreamReader(stream, "UTF-8")
        );

        StringBuilder result = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null)
            result.append(line);

        reader.close();
        return result.toString();
    }

    @Override
    protected void onPostExecute(String error) {
        if (error == null) {
            prefs.edit()
                .putString("token", sessionToken)
                .commit();

            if (statusText != null) {
                statusText.setText("  CONNECTED");
                statusText.setTextColor(ACCENT);
            }

            Toast.makeText(
                MainActivity.this,
                "PhonePanel connected successfully",
                Toast.LENGTH_LONG
            ).show();

            dialog.dismiss();
        } else {
            Toast.makeText(
                MainActivity.this,
                error,
                Toast.LENGTH_LONG
            ).show();
        }
    }
}
