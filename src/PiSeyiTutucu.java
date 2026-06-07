import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import java.util.Random;
import org.json.JSONObject;

public class PiSeyiTutucu {

    //String brokerIp = "tcp://192.168.1.103:1883";
    private static final String BROKER_URL = "tcp://192.168.1.103:1883"; // Mosquitto neredeyse oranın IP'si
    private static final String TOPIC_TAHMIN = "oyun/tahmin";
    private static final String TOPIC_CEVAP = "oyun/cevap";

    private static int hedefSayi;
    private static final Random random = new Random();


    void main() throws MqttException {
        yeniOyunBaslat();

        MqttClient client = new MqttClient(BROKER_URL, "RaspberryPi_Sayan");
        client.connect();
        System.out.println("[Pi] MQTT Bağlantısı kuruldu. Sayı tutuldu! Tahminler bekleniyor...");

        client.subscribe(TOPIC_TAHMIN, (topic, msg) -> {
            // Gelen her tahmini yeni bir Sanal Thread (Virtual Thread) içinde işle
            Thread.startVirtualThread(() -> {
                try {
                    String payload = new String(msg.getPayload());
                    JSONObject json = new JSONObject(payload);
                    int tahmin = json.getInt("tahmin");
                    int deneme = json.getInt("denemeSayisi");

                    System.out.println("[Pi] Gelen Tahmin: " + tahmin + " (Deneme: " + deneme + ")");

                    String durum;
                    boolean bitti = false;

                    if (tahmin == hedefSayi) {
                        durum = "TEBRİKLER";
                        bitti = true;
                    } else if (tahmin < hedefSayi) {
                        durum = "YUKARI";
                    } else {
                        durum = "AŞAĞI";
                    }

                    // Cevap JSON'ı hazırla
                    JSONObject cevapJson = new JSONObject();
                    cevapJson.put("durum", durum);

                    MqttMessage replyMsg = new MqttMessage(cevapJson.toString().getBytes());
                    client.publish(TOPIC_CEVAP, replyMsg);

                    if (bitti) {
                        System.out.println("[Pi] Sayı bildi! Yeni oyun başlatılıyor...\n---");
                        yeniOyunBaslat();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        });

    }//end main

    private static void yeniOyunBaslat() {
        hedefSayi = random.nextInt(100) + 1; // 1-100 arası
        // Geliştirici logu, hile değil :)
        System.out.println("[Sistem] Gizli Sayı Belirlendi: " + hedefSayi);
    }

}//end class
