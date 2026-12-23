package com.hackjklu.hackjklu.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hackjklu.hackjklu.entity.UserCred;
import com.hackjklu.hackjklu.entity.PasswordResetOtp;
import com.hackjklu.hackjklu.service.JwtService;
import com.hackjklu.hackjklu.service.UserService;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.apache.tika.exception.TikaException;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Scanner;

@RestController
@RequestMapping("/user")
public class UserController {
    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
    private final JwtService jwtService;
    private final String serpApiKey;

    @Autowired
    public UserController(UserService userService, JwtService jwtService,
                          @Value("${serpapi.api-key}") String serpApiKey) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.serpApiKey = serpApiKey;
    }

    @GetMapping("/hello")
    public String hello(){
        return "hello";
    }


    @PostMapping("/addUser")
    public Boolean addUser(@RequestParam String username, @RequestParam String email, @RequestParam String DOB, @RequestParam String phone, @RequestParam String password) {
        UserCred user = new UserCred(username, email, DOB, password , phone);
        return userService.addUser(user);
    }

    @PostMapping("/validate")
    public void verifyUser(@RequestParam String username , @RequestParam String password , HttpServletResponse response){
        Boolean validation = userService.authenticate(username , password);
        if (validation){
            // One token per login, put in an HttpOnly cookie that JwtAuthFilter checks later.
            String token = jwtService.generateToken(username);
            response.addCookie(jwtService.createLoginCookie(token));
            try {
                response.sendRedirect("/uploadresume.html");
            } catch (IOException e) {
                log.error("Request failed", e);
            }
        }
    }

    @GetMapping("/logout")
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate(); // Invalidate session
        }

        // Delete the login cookie (it used to clear "AUTH_COOKIE", which was never set)
        response.addCookie(jwtService.createLogoutCookie());
        try {
            response.sendRedirect("/login.html"); // Redirect to login page
        } catch (IOException e) {
            log.error("Request failed", e);
        }
    }

    @PostMapping("/resumeret")
    public void getResume(@RequestParam("file") MultipartFile multipart, HttpServletResponse response) throws TikaException, IOException {
        String promptMessage = "By referring to this resume, generate a search query for SerpAPI Google Jobs. Provide only the query value, nothing else. Include the region and years of experience. single profession only with multiple it gets confused" ;

        if (!multipart.getContentType().equalsIgnoreCase("application/pdf")) {
            log.warn("Rejected resume upload with content type {}", multipart.getContentType());
            return;
        }

        // 🔹 Extract text from resume
        String resumeText = userService.extractText(multipart);

        // 🔹 Generate job search query from Gemini API
        String jobQuery = userService.askGemini(promptMessage + " " + resumeText);

        // 🔹 Fetch job results
        log.info("Job search query from Gemini: {}", jobQuery);
        getJobResults(jobQuery , response);
    }

    public void getJobResults(String keyword, HttpServletResponse response) {
        try {
            // ✅ Encode keyword to handle spaces & special characters
            String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);

            // ✅ Construct API URL
            String apiUrl = "https://serpapi.com/search.json?engine=google_jobs&q="
                    + encodedKeyword + "&api_key=" + serpApiKey;

            // ✅ Make API Request
            HttpURLConnection connection = (HttpURLConnection) new URL(apiUrl).openConnection();
            connection.setRequestMethod("GET");

            Scanner scanner = new Scanner(connection.getInputStream());
            StringBuilder responseContent = new StringBuilder();
            while (scanner.hasNext()) {
                responseContent.append(scanner.nextLine());
            }
            scanner.close();

            // ✅ Parse JSON response
            JsonObject jsonResponse = JsonParser.parseString(responseContent.toString()).getAsJsonObject();
            JsonArray jobs = jsonResponse.getAsJsonArray("jobs_results");

            // ✅ Set response type as HTML
            response.setContentType("text/html");
            response.setCharacterEncoding("UTF-8");

            PrintWriter out = response.getWriter();

            // ✅ Generate dynamic HTML with CSS for horizontal layout
            out.println("<html><head><title>Job Listings</title>");
            out.println("<style>");
            out.println("body { font-family: Arial, sans-serif; padding: 20px; }");
            out.println(".job-container { display: flex; flex-wrap: nowrap; overflow-x: auto; gap: 15px; padding: 10px; }");
            out.println(".job-card { flex: 0 0 300px; border: 1px solid #ccc; padding: 15px; border-radius: 8px; box-shadow: 2px 2px 5px rgba(0, 0, 0, 0.1); background-color: #f9f9f9; }");
            out.println(".job-card h3 a { text-decoration: none; color: #007BFF; }");
            out.println(".job-card h3 a:hover { text-decoration: underline; }");
            out.println(".navbar {\n" +
                    "            background-color: #231834;\n" +
                    "            padding: 15px;\n" +
                    "            text-align: center;\n" +
                    "        }\n" +
                    "\n" +
                    "        .navbar a {\n" +
                    "            color: white;\n" +
                    "            margin: 0 15px;\n" +
                    "            text-decoration: none;\n" +
                    "            font-size: 16px;\n" +
                    "        }\n" +
                    "\n" +
                    "        .navbar a:hover {\n" +
                    "            color: #FF6600;\n" +
                    "        }");
            out.println("</style>");
            out.println("</head><body>");
            out.println("<h1>Job Listings</h1>");
            out.println("<div class='job-container'>");

            // ✅ Loop through job results and display them in cards
            for (int i = 0; i < jobs.size(); i++) {
                JsonObject job = jobs.get(i).getAsJsonObject();
                String title = job.get("title").getAsString();
                String company = job.get("company_name").getAsString();
                String location = job.has("location") ? job.get("location").getAsString() : "Not specified";
                String link = job.has("job_id") ? "https://www.google.com/search?q=" + URLEncoder.encode(title + " " + company, StandardCharsets.UTF_8) : "#";

                out.println("<div class='job-card'>");
                out.println("<h3><a href='" + link + "' target='_blank'>" + title + "</a></h3>");
                out.println("<p><strong>Company:</strong> " + company + "</p>");
                out.println("<p><strong>Location:</strong> " + location + "</p>");
                out.println("</div>");
            }

            out.println("</div></body></html>");
            out.close();

        } catch (IOException e) {
            log.error("Request failed", e);
        }
    }

    @GetMapping("/checkMail/{email}")
    public Boolean checkEmail(@PathVariable String email){
       return userService.checkEmail(email);
    }

    @PostMapping("/sendMail")
    public void sendEmail(@RequestBody PasswordResetOtp otpRequest ) throws MessagingException {
        userService.sendHtmlEmail(otpRequest.getEmailid() , otpRequest.getOtp());
    }

    @PostMapping("/checkOtp")
    public void checkOtp(@RequestParam String email , Integer otp , HttpServletResponse response) throws IOException {
        if (userService.otpValidate(email , otp)){
            response.sendRedirect("/updatePass.html");
        }else {
            response.sendRedirect("/verifyOtp.html");
        }
    }

    @GetMapping("getUserByEmail/{email}")
    public ResponseEntity<?> getUser(@PathVariable String email){
       return userService.findUserByEmail(email);
    }

    @PostMapping("/updatePass")
    public void updatePass(@RequestParam String email , @RequestParam String newpass , HttpServletResponse response) throws IOException {
        if(userService.updatePassword(email , newpass)){
            response.sendRedirect("/login.html");
        }
    }

    @PostMapping("/checkMail")
    public void verifyMail(@RequestParam String email, HttpServletResponse response) throws IOException, MessagingException {
        if (checkEmail(email)) {
            // Generate OTP and send email
            Integer otp = userService.generateRandomFiveDigitNumber();
            userService.sendHtmlEmail(email, otp);

            // Store the OTP in a session or database for later verification
            // session.setAttribute("otp", otp);  // Example for storing in session

            // Redirect to the next step (probably OTP input form)
            response.sendRedirect("/verifyOtp.html");  // Update URL as necessary
        } else {
            // Return an error message if the email is invalid
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);  // Set appropriate error status
            response.getWriter().write("Email not valid");
        }
    }



//    @PostMapping("updatePass")
//    public void checkPassword(@RequestParam String Otp , @RequestParam String)
}